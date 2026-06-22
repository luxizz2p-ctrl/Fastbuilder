package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.recordable.BlockRecordable;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class BlockBreakListener implements Listener {

    private final FastBuilderArena plugin;

    public BlockBreakListener(FastBuilderArena plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null) return;

        Location loc = event.getBlock().getLocation();
        boolean own = false;
        for (Location p : session.getPlacedBlocks()) {
            if (p.getBlockX() == loc.getBlockX() && p.getBlockY() == loc.getBlockY()
                    && p.getBlockZ() == loc.getBlockZ() && p.getWorld().equals(loc.getWorld())) {
                own = true; break;
            }
        }

        if (!own) { event.setCancelled(true); return; }

        session.getPlacedBlocks().removeIf(p ->
            p.getBlockX() == loc.getBlockX() && p.getBlockY() == loc.getBlockY()
            && p.getBlockZ() == loc.getBlockZ() && p.getWorld().equals(loc.getWorld()));

        // Grava quebra no replay ativo
        Replay replay = plugin.getReplayManager().getRecording(player.getUniqueId());
        if (replay != null && replay.isRecording()) {
            replay.record(new BlockRecordable(loc, event.getBlock().getType(), event.getBlock().getData(), true));
        }
    }
}
