package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.utils.FireworkHelper;
import com.fastbuilder.utils.Messages;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class PressurePlateListener implements Listener {

    private final FastBuilderArena plugin;

    public PressurePlateListener(FastBuilderArena plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL) return;
        Block block = event.getClickedBlock();
        if (block == null) return;
        Material mat = block.getType();
        if (mat != Material.GOLD_PLATE && mat != Material.IRON_PLATE
                && mat != Material.STONE_PLATE && mat != Material.WOOD_PLATE) return;

        Player player = event.getPlayer();
        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null || !session.isRunning() || session.isResetting()) return;

        // Placa deve estar dentro da largura da arena
        int halfWidth = plugin.getConfig().getInt("global-width", 4);
        Location spawn = session.getSpawn();
        if (spawn != null && !Utils.isInWidth(block.getLocation(), spawn, halfWidth)) return;

        session.setResetting(true);
        long elapsed = session.stopTimer();

        // Para gravacao e salva como score
        plugin.getReplayManager().stopRecording(session.getUuid(), true);

        session.addPoint();
        int pts = session.getPoints();

        long oldPb = plugin.getScoreboardManager().getPb(player.getUniqueId(), session.getArena().getName());
        plugin.getScoreboardManager().submitTime(player, session.getArena().getName(), elapsed);

        // Titulo configuravel
        String titleCfg    = plugin.getConfig().getString("title.score.title", "&f%time%");
        String subtitleCfg = plugin.getConfig().getString("title.score.subtitle", "&b%pontos%");
        String titleStr    = Utils.color(titleCfg
                .replace("%time%", PlayerSession.formatTime(elapsed) + "s")
                .replace("%pontos%", String.valueOf(pts)));
        String subtitleStr = Utils.color(subtitleCfg
                .replace("%time%", PlayerSession.formatTime(elapsed) + "s")
                .replace("%pontos%", String.valueOf(pts)));
        Utils.sendTitle(player, titleStr, subtitleStr, 5, 60, 5);

        sendMsg(player, elapsed, oldPb);

        // Fogos e sons (elapsed e oldPb ja sao ticks inteiros, comparacao direta)
        boolean isNewPb = (oldPb < 0 || elapsed < oldPb);
        Location plateLocation = block.getLocation();
        if (isNewPb) {
            FireworkHelper.launchPersonalBest(plugin, plateLocation);
            FireworkHelper.playSound(player,
                    "personal-best.enabled", "personal-best.sound",
                    "personal-best.volume", "personal-best.pitch",
                    plugin.getConfig());
        } else {
            // Score normal: so o som, sem fogos
            FireworkHelper.playSound(player,
                    "score.enabled", "score.sound",
                    "score.volume", "score.pitch",
                    plugin.getConfig());
        }

        Location spawnLoc = session.getSpawn();
        if (spawnLoc != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                for (Location loc : session.getPlacedBlocks()) loc.getBlock().setType(Material.AIR);
                session.clearBlocks();
                player.teleport(spawnLoc);
                PlayerMoveListener.giveItems(plugin, player, session.getSelectedBlock(), session.getSelectedData());
                session.setResetting(false);
            }, 30L);
        } else {
            for (Location loc : session.getPlacedBlocks()) loc.getBlock().setType(Material.AIR);
            session.clearBlocks();
            PlayerMoveListener.giveItems(plugin, player, session.getSelectedBlock(), session.getSelectedData());
            session.setResetting(false);
        }
    }

    private void sendMsg(Player player, long elapsed, long oldPb) {
        Messages msg = plugin.getMessages();
        player.sendMessage(msg.get("score.separator"));
        player.sendMessage("");
        player.sendMessage(msg.get("score.completed"));
        player.sendMessage("");
        if (oldPb < 0) {
            player.sendMessage(msg.format("score.time-first",
                    "%time%", PlayerSession.formatTime(elapsed)));
        } else {
            long diff = elapsed - oldPb;
            String col = diff <= 0 ? "&a" : "&c";
            player.sendMessage(msg.format("score.previous-pb",
                    "%time%", PlayerSession.formatTime(oldPb)));
            player.sendMessage(msg.format("score.time-diff",
                    "%time%", PlayerSession.formatTime(elapsed),
                    "%color%", col,
                    "%diff%", PlayerSession.formatDiff(elapsed, oldPb)));
        }
        player.sendMessage("");
        player.sendMessage(msg.get("score.separator"));
    }
}
