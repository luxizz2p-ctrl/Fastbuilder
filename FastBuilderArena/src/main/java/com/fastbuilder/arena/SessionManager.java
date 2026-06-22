package com.fastbuilder.arena;

import java.util.*;

public class SessionManager {

    private final Map<UUID, PlayerSession> sessions = new HashMap<>();

    public PlayerSession create(UUID uuid, ArenaData arena, int islandIndex) {
        PlayerSession s = new PlayerSession(uuid, arena, islandIndex);
        sessions.put(uuid, s);
        return s;
    }

    public PlayerSession get(UUID uuid)       { return sessions.get(uuid); }
    public boolean has(UUID uuid)             { return sessions.containsKey(uuid); }
    public void remove(UUID uuid)             { sessions.remove(uuid); }
    public Collection<PlayerSession> getAll() { return sessions.values(); }

    /** Primeira ilha livre da arena, -1 se todas ocupadas */
    public int getFreeIsland(ArenaData arena) {
        Set<Integer> occupied = new HashSet<>();
        for (PlayerSession s : sessions.values())
            if (s.getArena().getName().equals(arena.getName()))
                occupied.add(s.getIslandIndex());
        for (int i = 0; i < arena.getIslandCount(); i++)
            if (arena.getSpawn(i) != null && !occupied.contains(i)) return i;
        return -1;
    }

    /** UUID do jogador numa ilha, null se vazia */
    public UUID getPlayerOnIsland(String arenaName, int islandIndex) {
        for (Map.Entry<UUID, PlayerSession> e : sessions.entrySet())
            if (e.getValue().getArena().getName().equals(arenaName)
                    && e.getValue().getIslandIndex() == islandIndex)
                return e.getKey();
        return null;
    }
}
