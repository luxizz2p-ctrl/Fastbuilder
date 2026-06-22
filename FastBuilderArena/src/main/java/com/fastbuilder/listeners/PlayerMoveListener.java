package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.ArenaData;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.utils.HotbarItems;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;

@SuppressWarnings("deprecation")
public class PlayerMoveListener implements Listener {

    private final FastBuilderArena plugin;

    public PlayerMoveListener(FastBuilderArena plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom(), to = event.getTo();
        if (to == null) return;
        // Otimizacao: so verifica quando X, Y ou Z muda
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;

        Player player = event.getPlayer();
        // Durante replay: respeita limite lateral mas so teleporta pro spawn, sem sair do replay
        if (plugin.getReplayManager().isWatching(player.getUniqueId())) {
            PlayerSession replaySession = plugin.getSessionManager().get(player.getUniqueId());
            if (replaySession != null && to != null) {
                int halfWidth = plugin.getConfig().getInt("global-width", 4);
                Location rSpawn = replaySession.getSpawn();
                boolean outOfWidth = rSpawn != null && !com.fastbuilder.utils.Utils.isInWidth(to, rSpawn, halfWidth);
                boolean belowY     = to.getY() < getMinY(plugin, replaySession.getArena());
                if (outOfWidth || belowY) {
                    if (rSpawn != null) player.teleport(rSpawn);
                }
            }
            return;
        }
        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null || session.isResetting()) return;

        Location spawn = session.getSpawn();
        double minY   = getMinY(plugin, session.getArena());
        int halfWidth = plugin.getConfig().getInt("global-width", 4);

        boolean fellBelowY = to.getY() < minY;
        boolean outOfWidth = spawn != null && !Utils.isInWidth(to, spawn, halfWidth);

        if (fellBelowY || outOfWidth) {
            reset(plugin, player, session);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player p = (Player) event.getEntity();
        if (plugin.getSessionManager().get(p.getUniqueId()) == null) return;
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                || event.getCause() == EntityDamageEvent.DamageCause.VOID)
            event.setCancelled(true);
    }

    public static double getMinY(FastBuilderArena plugin, ArenaData arena) {
        if (arena.hasCustomMinY()) return arena.getCustomMinY();
        return plugin.getConfig().getDouble("global-min-y", 0.0);
    }

    public static void reset(FastBuilderArena plugin, Player player, PlayerSession session) {
        if (session.isResetting()) return;
        session.setResetting(true);
        long elapsedTicks = session.stopTimer();

        // Para gravacao e salva como lastRun (fall/fail)
        plugin.getReplayManager().stopRecording(session.getUuid(), false);

        for (Location loc : session.getPlacedBlocks()) loc.getBlock().setType(Material.AIR);
        session.clearBlocks();

        Location spawn = session.getSpawn();
        if (spawn != null) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                player.teleport(spawn);
                giveItems(plugin, player, session.getSelectedBlock(), session.getSelectedData());
                session.setResetting(false);
            });
        } else {
            session.setResetting(false);
        }
    }

    @SuppressWarnings("deprecation")
    public static void giveItems(FastBuilderArena plugin, Player player, Material block, byte data) {
        HotbarItems.giveArenaHotbar(plugin, player, block, data);
    }

    public static void giveItems(FastBuilderArena plugin, Player player) {
        giveItems(plugin, player, Material.SANDSTONE, (byte) 0);
    }
}
