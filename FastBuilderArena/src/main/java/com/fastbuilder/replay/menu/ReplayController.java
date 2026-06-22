package com.fastbuilder.replay.menu;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.utils.HotbarItems;
import com.fastbuilder.utils.Messages;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Conecta o ReplayPlayback (core, NMS) com a UI do jogador:
 * inventario de controles, estado salvo, action bar.
 */
public class ReplayController {

    private static final Map<UUID, SavedState> saved = new HashMap<>();
    private static final Map<UUID, BukkitTask> actionBarTasks = new HashMap<>();

    private static class SavedState {
        ItemStack[] inventory;
        GameMode gameMode;
        Location location;
    }

    public static void start(FastBuilderArena plugin, Player viewer, Replay replay) {
        Messages msg = plugin.getMessages();
        if (replay == null || replay.getLength() == 0) {
            msg.sendPrefixed(viewer, "replay.no-data");
            return;
        }

        UUID uuid = viewer.getUniqueId();

        SavedState state = new SavedState();
        state.inventory = viewer.getInventory().getContents().clone();
        state.gameMode  = viewer.getGameMode();
        state.location  = viewer.getLocation().clone();
        saved.put(uuid, state);

        PlayerSession session = plugin.getSessionManager().get(uuid);
        Location origin = (session != null && session.getSpawn() != null)
                ? session.getSpawn() : replay.getOrigin();

        ReplayPlayback playback = plugin.getReplayManager().startPlayback(viewer, replay, origin);

        viewer.setGameMode(GameMode.ADVENTURE);
        viewer.setAllowFlight(true);
        viewer.setFlying(true);
        viewer.teleport(origin);

        HotbarItems.giveReplayControls(plugin, viewer);
        playback.play();

        msg.sendPrefixed(viewer, "replay.started");
        startActionBarTask(plugin, viewer, playback);
    }

    public static void handleControl(FastBuilderArena plugin, Player viewer, int slot) {
        ReplayPlayback playback = plugin.getReplayManager().getPlayback(viewer.getUniqueId());
        if (playback == null) return;

        Messages msg = plugin.getMessages();

        if (slot == HotbarItems.getReplayControlSlot(plugin, "step-back")) {
            playback.stepBackward();
        } else if (slot == HotbarItems.getReplayControlSlot(plugin, "pause")) {
            if (playback.getState() == ReplayPlayback.State.PLAYING) {
                playback.pause();
                msg.send(viewer, "replay.paused");
            } else {
                playback.play();
                msg.send(viewer, "replay.playing");
            }
        } else if (slot == HotbarItems.getReplayControlSlot(plugin, "step-forward")) {
            playback.stepForward();
        } else if (slot == HotbarItems.getReplayControlSlot(plugin, "exit")) {
            stop(plugin, viewer);
        }
    }

    public static void stop(FastBuilderArena plugin, Player viewer) {
        UUID uuid = viewer.getUniqueId();
        plugin.getReplayManager().stopPlayback(uuid);

        BukkitTask task = actionBarTasks.remove(uuid);
        if (task != null) task.cancel();

        SavedState state = saved.remove(uuid);
        viewer.setAllowFlight(false);
        viewer.setFlying(false);
        if (state != null) {
            viewer.setGameMode(state.gameMode != null ? state.gameMode : GameMode.SURVIVAL);
            viewer.teleport(state.location);
            viewer.getInventory().setContents(state.inventory);
        } else {
            viewer.setGameMode(GameMode.SURVIVAL);
        }
        viewer.updateInventory();

        if (plugin.getSessionManager().get(uuid) != null) {
            plugin.getScoreboardManager().createScoreboard(viewer);
        }

        plugin.getMessages().sendPrefixed(viewer, "replay.left");
    }

    private static void startActionBarTask(FastBuilderArena plugin, Player viewer, ReplayPlayback playback) {
        UUID uuid = viewer.getUniqueId();
        BukkitTask existing = actionBarTasks.remove(uuid);
        if (existing != null) existing.cancel();

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!plugin.getReplayManager().isWatching(uuid)
                    || plugin.getReplayManager().getPlayback(uuid) != playback) {
                BukkitTask t = actionBarTasks.remove(uuid);
                if (t != null) t.cancel();
                return;
            }
            double cur = playback.getCurrentTick() * 0.05;
            double tot = playback.getTotalTicks() * 0.05;
            String path = playback.getState() == ReplayPlayback.State.PLAYING
                    ? "replay.action-bar-playing" : "replay.action-bar-paused";
            String bar = plugin.getMessages().format(path,
                    "%current%", String.format("%.3f", cur),
                    "%total%", String.format("%.3f", tot));
            Utils.sendActionBar(viewer, bar);
        }, 0L, 4L);

        actionBarTasks.put(uuid, task);
    }
}
