package com.fastbuilder.arena;

import com.fastbuilder.FastBuilderArena;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ArenaManager {

    private final FastBuilderArena plugin;
    private final Map<String, ArenaData> arenas = new HashMap<>();

    public ArenaManager(FastBuilderArena plugin) {
        this.plugin = plugin;
        load();
    }

    public ArenaData getArena(String name)  { return arenas.get(name.toLowerCase()); }
    public boolean exists(String name)      { return arenas.containsKey(name.toLowerCase()); }
    public Collection<ArenaData> getAll()   { return arenas.values(); }

    public ArenaData getOrCreate(String name) {
        return arenas.computeIfAbsent(name.toLowerCase(), ArenaData::new);
    }

    public void delete(String name) {
        arenas.remove(name.toLowerCase());
        plugin.getConfig().set("arenas." + name.toLowerCase(), null);
        plugin.saveConfig();
    }

    public void save(ArenaData arena) {
        String base = "arenas." + arena.getName();
        FileConfiguration cfg = plugin.getConfig();
        // Spawns
        for (int i = 0; i < arena.getIslandCount(); i++) {
            Location l = arena.getSpawn(i);
            if (l != null) saveLoc(cfg, base + ".spawns." + i, l);
        }
        // minY customizado
        if (arena.hasCustomMinY())
            cfg.set(base + ".minY", arena.getCustomMinY());
        plugin.saveConfig();
    }

    private void saveLoc(FileConfiguration cfg, String path, Location l) {
        cfg.set(path + ".world", l.getWorld().getName());
        cfg.set(path + ".x", l.getX());
        cfg.set(path + ".y", l.getY());
        cfg.set(path + ".z", l.getZ());
        cfg.set(path + ".yaw",   (double) l.getYaw());
        cfg.set(path + ".pitch", (double) l.getPitch());
    }

    private Location loadLoc(ConfigurationSection s) {
        if (s == null) return null;
        World w = Bukkit.getWorld(s.getString("world", ""));
        if (w == null) return null;
        return new Location(w,
                s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
    }

    public void load() {
        arenas.clear();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("arenas");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection a = sec.getConfigurationSection(key);
            if (a == null) continue;
            ArenaData data = new ArenaData(key);
            // Spawns
            ConfigurationSection spawnsSec = a.getConfigurationSection("spawns");
            if (spawnsSec != null) {
                for (String idxStr : spawnsSec.getKeys(false)) {
                    try {
                        int idx = Integer.parseInt(idxStr);
                        Location l = loadLoc(spawnsSec.getConfigurationSection(idxStr));
                        if (l != null) data.setSpawn(idx, l);
                    } catch (NumberFormatException ignored) {}
                }
            }
            // minY opcional
            if (a.contains("minY")) data.setCustomMinY(a.getDouble("minY"));
            arenas.put(key, data);
        }
    }
}
