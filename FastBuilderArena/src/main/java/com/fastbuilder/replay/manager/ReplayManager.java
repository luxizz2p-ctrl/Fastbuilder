package com.fastbuilder.replay.manager;

import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.replay.core.recordable.LocationRecordable;
import com.fastbuilder.replay.core.recordable.SneakRecordable;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ReplayManager {

    private final Plugin plugin;

    private final Map<UUID, Replay> recording  = new HashMap<>();
    private final Map<UUID, BukkitTask> recTasks = new HashMap<>(); // task de gravacao por tick
    private final Map<UUID, Boolean> lastSneak  = new HashMap<>();  // estado sneak anterior

    private final Map<UUID, Replay> lastRun   = new HashMap<>();
    private final Map<UUID, Replay> lastScore = new HashMap<>();
    private final Map<UUID, ReplayPlayback> playbacks = new HashMap<>();

    public ReplayManager(Plugin plugin) { this.plugin = plugin; }

    // ---- Gravacao ----

    public Replay startRecording(Player player, Location origin) {
        stopRecording(player.getUniqueId(), false);

        Replay replay = new Replay(origin);
        replay.addPlayer(player);
        replay.start();
        recording.put(player.getUniqueId(), replay);
        lastSneak.put(player.getUniqueId(), player.isSneaking());

        // Task que grava posicao A CADA TICK — garante NPC liso na reproducao
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline()) { stopRecording(player.getUniqueId(), false); return; }
            Replay r = recording.get(player.getUniqueId());
            if (r == null || !r.isRecording()) return;

            // Posicao a cada tick (sempre, mesmo parado)
            r.record(new LocationRecordable(player.getEntityId(), player.getLocation()));

            // Sneak: so grava quando muda (economiza espaco)
            boolean sneak = player.isSneaking();
            Boolean prev = lastSneak.get(player.getUniqueId());
            if (prev == null || sneak != prev) {
                r.record(new SneakRecordable(player.getEntityId(), sneak));
                lastSneak.put(player.getUniqueId(), sneak);
            }
        }, 1L, 1L);

        recTasks.put(player.getUniqueId(), task);
        return replay;
    }

    public Replay getRecording(UUID uuid) { return recording.get(uuid); }
    public boolean isRecording(UUID uuid) {
        Replay r = recording.get(uuid);
        return r != null && r.isRecording();
    }

    public Replay stopRecording(UUID uuid, boolean isScore) {
        BukkitTask task = recTasks.remove(uuid);
        if (task != null) task.cancel();
        lastSneak.remove(uuid);

        Replay replay = recording.remove(uuid);
        if (replay == null || !replay.isRecording()) return null;
        replay.end();

        if (isScore) lastScore.put(uuid, replay);
        else         lastRun.put(uuid, replay);
        return replay;
    }

    // ---- Replays salvos ----

    public boolean hasLastRun(UUID uuid)   { return lastRun.containsKey(uuid); }
    public boolean hasLastScore(UUID uuid) { return lastScore.containsKey(uuid); }
    public Replay getLastRun(UUID uuid)    { return lastRun.get(uuid); }
    public Replay getLastScore(UUID uuid)  { return lastScore.get(uuid); }

    // ---- Reproducao ----

    public ReplayPlayback startPlayback(Player viewer, Replay replay, Location origin) {
        stopPlayback(viewer.getUniqueId());
        ReplayPlayback playback = new ReplayPlayback(plugin, replay, origin);
        playback.addListener(viewer);
        playback.setup();
        playbacks.put(viewer.getUniqueId(), playback);
        return playback;
    }

    public ReplayPlayback getPlayback(UUID uuid) { return playbacks.get(uuid); }
    public boolean isWatching(UUID uuid) { return playbacks.containsKey(uuid); }

    public void stopPlayback(UUID uuid) {
        ReplayPlayback pb = playbacks.remove(uuid);
        if (pb != null) pb.end();
    }

    public void cleanup(UUID uuid) {
        stopPlayback(uuid);
        stopRecording(uuid, false);
    }

    /** Chamado no onDisable do plugin — cancela todas as tasks e encerra tudo. */
    public void shutdown() {
        // Cancela todas as tasks de gravacao ativas
        for (BukkitTask task : recTasks.values()) {
            if (task != null) task.cancel();
        }
        recTasks.clear();

        // Encerra gravacoes em andamento sem salvar (servidor esta desligando)
        for (Replay r : recording.values()) {
            if (r.isRecording()) r.end();
        }
        recording.clear();
        lastSneak.clear();

        // Encerra reproducoes ativas (remove NPCs, restaura nada pois nao ha mais tempo)
        for (ReplayPlayback pb : playbacks.values()) {
            if (pb != null) pb.end();
        }
        playbacks.clear();
    }
}
