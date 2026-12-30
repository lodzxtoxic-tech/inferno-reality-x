package com.inferno.realityx;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public class InfernoClient implements ClientModInitializer {
    static Config config;
    private static boolean hud = true, useWasDown, wasDead;
    private static final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static int combo, landingTicks, good, failed;
    private static double fallen, maceFall, maceBest;
    private static long cueAt, cueShown, reaction = -1, placed, crystal = -1;
    private static long lastHit;
    private static KeyMapping.Category category;

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.infernorealityx." + name, InputConstants.Type.KEYBOARD, code, category));
    }

    static boolean privateWorld(Minecraft mc) {
        return mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("infernorealityx", "main"));
        KeyMapping menu = key("menu", InputConstants.KEY_RSHIFT), toggleHud = key("hud", InputConstants.KEY_F7),
            panic = key("panic", InputConstants.KEY_INSERT), mark = key("waypoint", InputConstants.KEY_Y),
            pos1 = key("pos1", InputConstants.KEY_J), pos2 = key("pos2", InputConstants.KEY_K),
            fill = key("fill", InputConstants.KEY_U), sphere = key("sphere", InputConstants.KEY_V),
            undo = key("undo", InputConstants.KEY_Z),
            walls = key("walls", InputConstants.KEY_B), copy = key("copy", InputConstants.KEY_N),
            paste = key("paste", InputConstants.KEY_M);

        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            for (int i = 0; i < clicks; i++) left.add(System.currentTimeMillis());
            return false; // never changes the attack
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) {
                combo++; lastHit = System.currentTimeMillis();
                if (player.getMainHandItem().is(Items.MACE)) {
                    maceFall = player.fallDistance; maceBest = Math.max(maceBest, maceFall);
                }
                if (placed > 0 && lastHit - placed < 3000) { crystal = lastHit - placed; placed = 0; }
            }
            return net.minecraft.world.InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.gui.setScreen(new Menu());
            while (toggleHud.consumeClick()) hud = !hud;
            while (panic.consumeClick()) { config.enabled.clear(); Builder.reset(); config.save(); }
            if (mc.player == null || mc.level == null) { Builder.reset(); return; }

            long now = System.currentTimeMillis();
            boolean use = mc.options.keyUse.isDown();
            if (use && !useWasDown) {
                right.add(now);
                if (mc.player.getMainHandItem().is(Items.END_CRYSTAL)) placed = now;
            }
            shield(mc, use, now);
            useWasDown = use;
            left.removeIf(t -> now - t > 1000);
            right.removeIf(t -> now - t > 1000);
            if (now - lastHit > 3000 || mc.player.hurtTime > 0) combo = 0;

            clutch(mc.player);
            boolean dead = mc.player.isDeadOrDying();
            if (dead && !wasDead) { config.deaths.put(world(mc), position(mc)); config.save(); }
            wasDead = dead;

            while (mark.consumeClick()) {
                config.waypoints.add(world(mc) + "|" + position(mc));
                if (config.waypoints.size() > 20) config.waypoints.removeFirst();
                config.save();
            }
            if (config.enabled.contains(Module.SPRINT) && privateWorld(mc) && mc.options.keyUp.isDown()
                    && !mc.player.isShiftKeyDown() && !mc.player.horizontalCollision
                    && mc.player.getFoodData().getFoodLevel() > 6) mc.player.setSprinting(true);

            while (pos1.consumeClick()) Builder.select(mc, true);
            while (pos2.consumeClick()) Builder.select(mc, false);
            while (fill.consumeClick()) Builder.build(mc, Builder.BOX);
            while (sphere.consumeClick()) Builder.build(mc, Builder.SPHERE);
            while (walls.consumeClick()) Builder.build(mc, Builder.WALLS);
            while (copy.consumeClick()) Builder.copy(mc);
            while (paste.consumeClick()) Builder.paste(mc);
            while (undo.consumeClick()) Builder.undo(mc);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("infernorealityx", "hud"),
            (g, delta) -> render(g));
    }

    // Practice only: shows a cue at a random time and measures how fast you press use.
    private static void shield(Minecraft mc, boolean use, long now) {
        boolean holding = mc.player.getMainHandItem().is(Items.SHIELD) || mc.player.getOffhandItem().is(Items.SHIELD);
        if (!config.enabled.contains(Module.SHIELD) || !holding || mc.gui.screen() != null) { cueAt = cueShown = 0; return; }
        if (cueShown > 0) {
            if (use) { reaction = now - cueShown; cueShown = 0; }
            else if (now - cueShown > 2000) { reaction = -1; cueShown = 0; }
        } else if (use) cueAt = 0; // pressing early restarts the wait
        else if (cueAt == 0) cueAt = now + 1500 + (long) (Math.random() * 3000);
        else if (now >= cueAt) { cueShown = now; cueAt = 0; }
    }

    private static void clutch(net.minecraft.client.player.LocalPlayer p) {
        if (p.getAbilities().invulnerable || p.getAbilities().flying || p.isFallFlying()) {
            fallen = 0; landingTicks = 0; return;
        }
        fallen = Math.max(fallen, p.fallDistance);
        if (fallen > 3 && (p.onGround() || p.isInWater() || p.isPassenger())) { landingTicks = 10; fallen = 0; }
        if (p.onGround() || p.isInWater()) fallen = 0;
        if (landingTicks > 0) {
            if (p.hurtTime > 0 || p.isDeadOrDying()) { failed++; landingTicks = 0; }
            else if (--landingTicks == 0) good++;
        }
    }

    static String world(Minecraft mc) {
        if (mc.getSingleplayerServer() != null) return mc.getSingleplayerServer().getWorldData().getLevelName().replace('|', '_');
        return mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "unknown";
    }

    private static String position(Minecraft mc) {
        var p = mc.player.blockPosition();
        return p.getX() + " " + p.getY() + " " + p.getZ() + " " + mc.level.dimension().identifier().getPath();
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (!hud || p == null || mc.level == null || mc.gui.screen() != null) return;
        List<String> lines = new ArrayList<>();
        for (Module m : config.enabled) {
            switch (m) {
                case CPS -> lines.add("CPS " + left.size() + " | " + right.size());
                case REACH -> {
                    if (mc.hitResult instanceof EntityHitResult hit)
                        lines.add(String.format("Distance %.2f", p.getEyePosition().distanceTo(hit.getLocation())));
                }
                case COMBO -> lines.add("Combo " + combo);
                case COOLDOWN -> lines.add("Cooldown " + (int) (p.getAttackStrengthScale(0) * 100) + "%");
                case ARMOR -> {
                    for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                        var item = p.getItemBySlot(s);
                        if (item.isDamageableItem())
                            lines.add(item.getHoverName().getString() + " " + (item.getMaxDamage() - item.getDamageValue()));
                    }
                }
                case TOTEMS -> {
                    int n = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0;
                    for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) n++;
                    lines.add("Totems " + n);
                }
                case POTIONS -> {
                    for (var e : p.getActiveEffects())
                        lines.add(e.getEffect().value().getDisplayName().getString() + " "
                            + (e.isInfiniteDuration() ? "∞" : e.getDuration() / 20 + "s"));
                }
                case FALL -> { if (p.fallDistance > 1) lines.add(String.format("Fall %.1f", (double) p.fallDistance)); }
                case SPEED -> lines.add(String.format("%.1f b/s %s",
                    Math.hypot(p.getX() - p.xOld, p.getZ() - p.zOld) * 20, p.getDirection().getName()));
                case FPS -> {
                    Runtime r = Runtime.getRuntime();
                    lines.add("FPS " + mc.getFps() + " | RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB");
                }
                case COORDS -> {
                    lines.add("XYZ " + position(mc));
                    mc.level.getBiome(p.blockPosition()).unwrapKey()
                        .ifPresent(k -> lines.add("Biome " + k.identifier().getPath()));
                }
                case MARKS -> {
                    String here = world(mc), death = config.deaths.get(here);
                    if (death != null) lines.add("Death: " + death);
                    var mine = config.waypoints.stream().filter(w -> w.startsWith(here + "|")).toList();
                    for (int i = Math.max(0, mine.size() - 3); i < mine.size(); i++)
                        lines.add("WP" + (i + 1) + ": " + mine.get(i).substring(here.length() + 1));
                }
                case LANDING -> {
                    var pos = p.blockPosition();
                    int n = 0;
                    while (n < 128 && mc.level.getBlockState(pos.below(n + 1)).isAir()) n++;
                    if (n > 2) lines.add("Ground " + (n < 128 ? n + " blocks below" : "128+ below"));
                }
                case CLUTCH -> lines.add("Clutch safe " + good + " | hurt " + failed);
                case CROSSHAIR -> {
                    int x = g.guiWidth() / 2, cy = g.guiHeight() / 2;
                    int color = mc.hitResult instanceof EntityHitResult ? 0xFFFF2020 : 0xFFB060FF;
                    g.fill(x - 6, cy, x - 2, cy + 1, color); g.fill(x + 3, cy, x + 7, cy + 1, color);
                    g.fill(x, cy - 6, x + 1, cy - 2, color); g.fill(x, cy + 3, x + 1, cy + 7, color);
                }
                case SHIELD -> lines.add(cueShown > 0 ? ">>> BLOCK NOW <<<"
                    : "Shield reaction " + (reaction < 0 ? "-" : reaction + " ms"));
                case MACE -> lines.add(String.format("Mace hit fall %.1f | best %.1f", maceFall, maceBest));
                case CRYSTAL -> lines.add("Use-to-hit " + (crystal < 0 ? "-" : crystal + " ms"));
                case SPRINT -> {}
            }
        }
        int y = config.corner < 2 ? 4 : g.guiHeight() - 4 - lines.size() * 11;
        for (String line : lines) {
            int x = config.corner % 2 == 0 ? 4 : g.guiWidth() - 4 - mc.font.width(line);
            g.fill(x - 2, y - 1, x + 2 + mc.font.width(line), y + 9, 0x90120818);
            g.text(mc.font, line, x, y, 0xFFFF4D4D, true);
            y += 11;
        }
    }
}
