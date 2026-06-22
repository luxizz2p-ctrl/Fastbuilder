package com.fastbuilder.replay;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.replay.core.ReplayPlayback;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleSneakEvent;

public class ReplaySneakListener implements Listener {

    private final FastBuilderArena plugin;

    public ReplaySneakListener(FastBuilderArena plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;

        Player player = event.getPlayer();
        if (!plugin.getReplayManager().isWatching(player.getUniqueId())) return;

        ReplayPlayback playback = plugin.getReplayManager().getPlayback(player.getUniqueId());
        if (playback == null || !playback.isCameraAttached(player)) return;

        playback.detachCamera(player);
        plugin.getMessages().sendPrefixed(player, "replay.npc-detached");
    }
}
