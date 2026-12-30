package com.inferno.realityx;

import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public Set<Module> enabled = EnumSet.of(Module.FPS, Module.COORDS, Module.ARMOR, Module.CPS);
    public List<String> waypoints = new ArrayList<>();
    public Map<String, String> deaths = new HashMap<>();
    public int corner; // 0 top left, 1 top right, 2 bottom left, 3 bottom right
    public int[] original; // video settings before the first profile was applied

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("infernorealityx.json");
    private static final Path BACKUP = FILE.resolveSibling("infernorealityx.json.bak");

    static Config load() {
        for (Path p : new Path[] {FILE, BACKUP}) {
            try {
                Config c = new GsonBuilder().create().fromJson(Files.readString(p), Config.class);
                if (c != null && c.enabled != null && c.waypoints != null && c.deaths != null) {
                    c.enabled.remove(null);
                    return c;
                }
            } catch (Exception e) {
                if (Files.exists(p)) System.err.println("[InfernoX] Unreadable config " + p + ": " + e);
            }
        }
        return new Config();
    }

    void save() {
        try {
            Path tmp = FILE.resolveSibling("infernorealityx.json.tmp");
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().create().toJson(this));
            if (Files.exists(FILE)) Files.copy(FILE, BACKUP, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            System.err.println("[InfernoX] Save failed: " + e);
        }
    }
}
