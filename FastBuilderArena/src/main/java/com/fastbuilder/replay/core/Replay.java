package com.fastbuilder.replay.core;

import com.fastbuilder.replay.core.recordable.EntityAddRecordable;
import com.fastbuilder.replay.core.recordable.ItemHeldRecordable;
import com.fastbuilder.replay.core.recordable.LocationRecordable;
import com.fastbuilder.replay.core.recordable.SneakRecordable;
import com.fastbuilder.replay.npc.ReplaySkin;
import net.minecraft.server.v1_8_R3.MinecraftServer;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Grava acoes tick a tick usando MinecraftServer.currentTick (igual ao
 * timer principal do plugin -- mesma unidade, 1 tick = 0.05s).
 * Baseado na Replay.java da ReplayAPI de hi12167pies.
 */
public class Replay {

    public static final int MAX_TICKS = 2400; // 120 segundos

    private int startTick = -1;
    private int length;
    private boolean recording = false;

    private final Location origin;
    private final Set<Integer> recordingEntities = new HashSet<>();
    private final Map<Integer, List<Recordable>> replayData = new HashMap<>();
    private final Map<Integer, EntityInfo> entityInfo = new HashMap<>();

    public Replay(Location origin) {
        this.origin = origin.clone();
    }

    public Map<Integer, List<Recordable>> getReplayData() { return replayData; }
    public Map<Integer, EntityInfo> getEntityInfo() { return entityInfo; }
    public boolean isRecording() { return recording; }
    public Location getOrigin() { return origin; }
    public int getLength() { return length; }

    public int getTick() {
        if (startTick == -1) return 0;
        return MinecraftServer.currentTick - startTick;
    }

    public void start() {
        startTick = MinecraftServer.currentTick;
        recording = true;
        recordingEntities.addAll(entityInfo.keySet());
    }

    public void end() {
        length = getTick();
        recording = false;
    }

    public void record(Recordable recordable) {
        if (getTick() >= MAX_TICKS) return; // limite de gravacao
        int tick = getTick();
        replayData.computeIfAbsent(tick, k -> new ArrayList<>()).add(recordable);
        recordable.onRecord(this);
    }

    public void addEntity(int id, EntityInfo info) {
        if (entityInfo.containsKey(id)) return;
        if (isRecording()) {
            record(new EntityAddRecordable(id, info));
            recordingEntities.add(id);
        } else {
            entityInfo.put(id, info);
        }
    }

    public void removePlayer(Player player) {
        recordingEntities.remove(player.getEntityId());
    }

    public boolean hasPlayer(Player player) { return entityInfo.containsKey(player.getEntityId()); }
    public boolean isRecordingPlayer(Player player) { return recordingEntities.contains(player.getEntityId()); }

    /** Adiciona o jogador ao replay, gravando o estado atual dele */
    public void addPlayer(Player player) {
        if (entityInfo.containsKey(player.getEntityId())) return;

        addEntity(player.getEntityId(), new EntityInfo(player.getName(), ReplaySkin.from(player)));

        record(new LocationRecordable(player.getEntityId(), player.getLocation()));
        record(new SneakRecordable(player.getEntityId(), player.isSneaking()));

        if (player.getItemInHand() != null) {
            record(new ItemHeldRecordable(player.getEntityId(),
                    player.getItemInHand().getType(),
                    player.getItemInHand().getData().getData()));
        }
    }
}
