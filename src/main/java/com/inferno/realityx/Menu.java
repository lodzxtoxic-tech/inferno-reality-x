package com.inferno.realityx;

import java.util.*;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class Menu extends Screen {
    // name, render distance, simulation distance, entity distance %, shadows, clouds
    private static final Object[][] PROFILES = {
        {"Potato", 4, 5, 50, false, false}, {"Low", 6, 5, 75, false, false},
        {"Balanced", 10, 8, 100, true, true}, {"Extreme", 2, 5, 50, false, false}};
    private String preview = "";

    Menu() { super(Component.literal("INFERNO REALITY X")); }

    private int left() { return width / 2 - 150; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xD0100716);
        g.text(font, "INFERNO REALITY X", left(), 8, 0xFFFF3030, true);
        int i = 0;
        for (Module m : Module.values()) {
            boolean on = InfernoClient.config.enabled.contains(m);
            button(g, left() + (i % 2) * 152, 22 + (i / 2) * 14, 148,
                m.category.substring(0, 2) + " · " + m.label, on);
            i++;
        }
        for (i = 0; i < PROFILES.length; i++) button(g, left() + i * 76, 166, 72, (String) PROFILES[i][0], false);
        button(g, left(), 182, 148, "Restore my settings", false);
        button(g, left() + 152, 182, 148, "Move HUD corner", false);
        g.text(font, preview, left(), 198, 0xFFCCCCCC, false);
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean on) {
        g.fill(x, y, x + w, y + 13, on ? 0xFF8B1020 : 0xFF2A1440);
        g.text(font, label, x + 4, y + 3, 0xFFFFFFFF, false);
    }

    private static boolean inside(MouseButtonEvent e, int x, int y, int w) {
        return e.x() >= x && e.x() < x + w && e.y() >= y && e.y() < y + 13;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        Config c = InfernoClient.config;
        int i = 0;
        for (Module m : Module.values()) {
            if (inside(e, left() + (i % 2) * 152, 22 + (i / 2) * 14, 148)) {
                if (!c.enabled.remove(m)) c.enabled.add(m);
                c.save();
                return true;
            }
            i++;
        }
        if (inside(e, left() + 152, 182, 148)) {
            c.corner = Math.floorMod(c.corner + 1, 4);
            c.save();
            return true;
        }
        var o = minecraft.options;
        for (i = 0; i < PROFILES.length; i++) {
            if (!inside(e, left() + i * 76, 166, 72)) continue;
            Object[] p = PROFILES[i];
            String text = p[0] + ": view " + p[1] + ", sim " + p[2] + ", entities " + p[3] + "% - click again";
            if (!text.equals(preview)) { preview = text; return true; }
            if (c.original == null) c.original = new int[] {o.renderDistance().get(), o.simulationDistance().get(),
                (int) (o.entityDistanceScaling().get() * 100), o.entityShadows().get() ? 1 : 0, o.cloudStatus().get().ordinal()};
            apply((int) p[1], (int) p[2], (int) p[3], (boolean) p[4], (boolean) p[5] ? CloudStatus.FAST : CloudStatus.OFF);
            preview = p[0] + " applied";
            return true;
        }
        if (inside(e, left(), 182, 148) && c.original != null) {
            int[] s = c.original;
            apply(s[0], s[1], s[2], s[3] == 1, CloudStatus.values()[s[4]]);
            c.original = null;
            c.save();
            preview = "Restored";
            return true;
        }
        return super.mouseClicked(e, doubled);
    }

    private void apply(int view, int sim, int entities, boolean shadows, CloudStatus clouds) {
        var o = minecraft.options;
        o.renderDistance().set(view);
        o.simulationDistance().set(sim);
        o.entityDistanceScaling().set(entities / 100.0);
        o.entityShadows().set(shadows);
        o.cloudStatus().set(clouds);
        o.save();
        InfernoClient.config.save();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
