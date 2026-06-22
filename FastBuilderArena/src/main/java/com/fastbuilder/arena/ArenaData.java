package com.fastbuilder.arena;

import org.bukkit.Location;
import java.util.ArrayList;
import java.util.List;

public class ArenaData {

    private final String name;
    private final List<Location> spawns = new ArrayList<>();
    private double customMinY = Double.MIN_VALUE; // MIN_VALUE = nao setado

    public ArenaData(String name) { this.name = name; }

    public void setSpawn(int island, Location loc) {
        while (spawns.size() <= island) spawns.add(null);
        spawns.set(island, loc);
    }

    public Location getSpawn(int island) {
        if (island < 0 || island >= spawns.size()) return null;
        return spawns.get(island);
    }

    public int getIslandCount() { return spawns.size(); }
    public List<Location> getSpawns() { return spawns; }

    public boolean hasAtLeastOneSpawn() {
        for (Location l : spawns) if (l != null) return true;
        return false;
    }

    public boolean hasCustomMinY() { return customMinY != Double.MIN_VALUE; }
    public double getCustomMinY()  { return customMinY; }
    public void setCustomMinY(double y) { this.customMinY = y; }

    public String getName() { return name; }
}
