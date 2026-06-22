package com.fastbuilder.commands;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.ArenaData;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.listeners.PlayerMoveListener;
import com.fastbuilder.utils.Messages;
import com.fastbuilder.utils.Utils;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FastBuilderCommand implements CommandExecutor {

    private final FastBuilderArena plugin;
    private final Messages msg;

    public FastBuilderCommand(FastBuilderArena plugin) {
        this.plugin = plugin;
        this.msg = plugin.getMessages();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            msg.send(sender, "general.players-only");
            return true;
        }
        Player p = (Player) sender;
        if (args.length == 0) {
            help(p);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // ==================== PLAYER COMMANDS ====================

            case "join": {
                if (args.length < 2) {
                    msg.sendPrefixed(p, "fb.join-usage");
                    return true;
                }
                ArenaData arena = plugin.getArenaManager().getArena(args[1]);
                if (arena == null) {
                    msg.sendPrefixed(p, "fb.arena-not-found");
                    return true;
                }
                if (!arena.hasAtLeastOneSpawn()) {
                    msg.sendPrefixed(p, "fb.no-spawns");
                    return true;
                }

                int island = plugin.getSessionManager().getFreeIsland(arena);
                if (island == -1) {
                    msg.sendPrefixed(p, "fb.islands-full");
                    return true;
                }

                if (plugin.getSessionManager().has(p.getUniqueId())) {
                    PlayerSession old = plugin.getSessionManager().get(p.getUniqueId());
                    old.setResetting(true);
                    old.stopTimer();
                    for (Location loc : old.getPlacedBlocks())
                        if (loc.getBlock().getType() != Material.AIR)
                            loc.getBlock().setType(Material.AIR);
                    plugin.getSessionManager().remove(p.getUniqueId());
                }

                plugin.getSessionManager().create(p.getUniqueId(), arena, island);
                p.setGameMode(GameMode.SURVIVAL);
                p.teleport(arena.getSpawn(island));
                PlayerMoveListener.giveItems(plugin, p, Material.SANDSTONE, (byte) 0);
                plugin.getScoreboardManager().createScoreboard(p);
                Utils.sendTitle(p,
                        msg.get("fb.join-title"),
                        msg.format("fb.join-subtitle", "%arena%", arena.getName()),
                        10, 40, 10);
                break;
            }

            case "exit": {
                if (!plugin.getSessionManager().has(p.getUniqueId())) {
                    msg.sendPrefixed(p, "fb.not-in-arena");
                    return true;
                }
                PlayerSession session = plugin.getSessionManager().get(p.getUniqueId());
                session.setResetting(true);
                session.stopTimer();
                for (Location loc : session.getPlacedBlocks())
                    if (loc.getBlock().getType() != Material.AIR)
                        loc.getBlock().setType(Material.AIR);
                p.getInventory().clear();
                p.updateInventory();
                plugin.getSessionManager().remove(p.getUniqueId());
                plugin.getScoreboardManager().removeScoreboard(p);
                plugin.getReplayManager().stopPlayback(p.getUniqueId());
                msg.sendPrefixed(p, "fb.exit-success", "%points%", String.valueOf(session.getPoints()));
                break;
            }

            case "stats": {
                if (!plugin.getSessionManager().has(p.getUniqueId())) {
                    msg.sendPrefixed(p, "fb.not-in-arena");
                    return true;
                }
                PlayerSession session = plugin.getSessionManager().get(p.getUniqueId());
                p.sendMessage(msg.get("fb.stats-header"));
                p.sendMessage(msg.format("fb.stats-arena", "%arena%", session.getArena().getName()));
                p.sendMessage(msg.format("fb.stats-island", "%island%", String.valueOf(session.getIslandIndex() + 1)));
                p.sendMessage(msg.format("fb.stats-points", "%points%", String.valueOf(session.getPoints())));
                p.sendMessage(msg.format("fb.stats-time", "%time%", formatTime(session.getElapsedTime())));
                p.sendMessage(msg.get("fb.stats-footer"));
                break;
            }

            case "leaderboard": {
                String arenaName = (args.length >= 2) ? args[1] : null;
                p.sendMessage(msg.get("fb.leaderboard-header"));

                if (arenaName != null) {
                    ArenaData arena = plugin.getArenaManager().getArena(arenaName);
                    if (arena == null) {
                        msg.sendPrefixed(p, "fb.arena-not-found");
                        return true;
                    }
                    p.sendMessage(msg.format("fb.leaderboard-arena", "%arena%", arena.getName()));
                }

                p.sendMessage(msg.get("fb.leaderboard-coming-soon"));
                p.sendMessage(msg.get("fb.leaderboard-footer"));
                break;
            }

            // ==================== ADMIN COMMANDS ====================

            case "setspawn": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 3) {
                    msg.sendPrefixed(p, "fb.setspawn-usage");
                    return true;
                }
                int island;
                try {
                    island = Integer.parseInt(args[1]) - 1;
                }
                catch (NumberFormatException e) {
                    msg.sendPrefixed(p, "fb.setspawn-invalid-island");
                    return true;
                }
                if (island < 0) {
                    msg.sendPrefixed(p, "fb.setspawn-island-min");
                    return true;
                }
                ArenaData arena = plugin.getArenaManager().getOrCreate(args[2]);
                arena.setSpawn(island, p.getLocation());
                plugin.getArenaManager().save(arena);
                msg.sendPrefixed(p, "fb.setspawn-success",
                        "%island%", String.valueOf(island + 1),
                        "%arena%", arena.getName());
                break;
            }

            case "sety": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 2) {
                    msg.sendPrefixed(p, "fb.sety-usage");
                    return true;
                }
                ArenaData arena = plugin.getArenaManager().getOrCreate(args[1]);
                double y = (args.length >= 3)
                        ? Double.parseDouble(args[2])
                        : p.getLocation().getY();
                arena.setCustomMinY(y);
                plugin.getArenaManager().save(arena);
                msg.sendPrefixed(p, "fb.sety-success",
                        "%arena%", arena.getName(),
                        "%y%", String.format("%.1f", y));
                break;
            }

            case "list": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                p.sendMessage(msg.get("fb.list-header"));
                if (plugin.getArenaManager().getAll().isEmpty()) {
                    p.sendMessage(msg.get("fb.list-empty"));
                } else {
                    for (ArenaData a : plugin.getArenaManager().getAll()) {
                        String minY = a.hasCustomMinY()
                                ? String.format("%.1f", a.getCustomMinY())
                                : "global(" + plugin.getConfig().getDouble("global-min-y", 0) + ")";
                        p.sendMessage(msg.format("fb.list-entry",
                                "%arena%", a.getName(),
                                "%islands%", String.valueOf(a.getIslandCount()),
                                "%miny%", minY));
                    }
                }
                p.sendMessage(msg.get("fb.list-footer"));
                break;
            }

            case "delete": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 2) {
                    msg.sendPrefixed(p, "fb.delete-usage");
                    return true;
                }
                if (!plugin.getArenaManager().exists(args[1])) {
                    msg.sendPrefixed(p, "fb.arena-not-found");
                    return true;
                }
                plugin.getArenaManager().delete(args[1]);
                msg.sendPrefixed(p, "fb.delete-success");
                break;
            }

            case "create": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 2) {
                    msg.sendPrefixed(p, "fb.create-usage");
                    return true;
                }
                String arenaName = args[1];
                if (plugin.getArenaManager().exists(arenaName)) {
                    msg.sendPrefixed(p, "fb.create-already-exists");
                    return true;
                }
                ArenaData newArena = plugin.getArenaManager().getOrCreate(arenaName);
                plugin.getArenaManager().save(newArena);
                msg.sendPrefixed(p, "fb.create-success", "%arena%", arenaName);
                break;
            }

            case "tp": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 3) {
                    msg.sendPrefixed(p, "fb.tp-usage");
                    return true;
                }
                ArenaData arena = plugin.getArenaManager().getArena(args[1]);
                if (arena == null) {
                    msg.sendPrefixed(p, "fb.arena-not-found");
                    return true;
                }
                int island;
                try {
                    island = Integer.parseInt(args[2]) - 1;
                }
                catch (NumberFormatException e) {
                    msg.sendPrefixed(p, "fb.tp-invalid-island");
                    return true;
                }
                if (island < 0 || island >= arena.getIslandCount()) {
                    msg.sendPrefixed(p, "fb.tp-island-out-of-range");
                    return true;
                }
                p.teleport(arena.getSpawn(island));
                msg.sendPrefixed(p, "fb.tp-success",
                        "%arena%", arena.getName(),
                        "%island%", String.valueOf(island + 1));
                break;
            }

            case "edit": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                if (args.length < 2) {
                    msg.sendPrefixed(p, "fb.edit-usage");
                    return true;
                }
                ArenaData arena = plugin.getArenaManager().getArena(args[1]);
                if (arena == null) {
                    msg.sendPrefixed(p, "fb.arena-not-found");
                    return true;
                }
                p.setGameMode(GameMode.CREATIVE);
                p.teleport(arena.getSpawn(0));
                msg.sendPrefixed(p, "fb.edit-success", "%arena%", arena.getName());
                break;
            }

            case "reload": {
                if (!p.hasPermission("fb.admin")) {
                    noPerms(p);
                    return true;
                }
                plugin.reloadConfig();
                plugin.getMessages().reload();
                plugin.getArenaManager().load();
                msg.sendPrefixed(p, "fb.reload-success");
                break;
            }

            default: help(p);
        }
        return true;
    }

    private void noPerms(Player p) {
        msg.sendPrefixed(p, "general.no-permission");
    }

    private void help(Player p) {
        p.sendMessage(msg.get("fb.help-header"));
        p.sendMessage(msg.get("fb.help-join"));
        p.sendMessage(msg.get("fb.help-exit"));
        p.sendMessage(msg.get("fb.help-stats"));
        p.sendMessage(msg.get("fb.help-leaderboard"));

        if (p.hasPermission("fb.admin")) {
            p.sendMessage(msg.get("fb.help-admin-header"));
            p.sendMessage(msg.get("fb.help-setspawn"));
            p.sendMessage(msg.get("fb.help-sety"));
            p.sendMessage(msg.get("fb.help-list"));
            p.sendMessage(msg.get("fb.help-delete"));
            p.sendMessage(msg.get("fb.help-create"));
            p.sendMessage(msg.get("fb.help-tp"));
            p.sendMessage(msg.get("fb.help-edit"));
            p.sendMessage(msg.get("fb.help-reload"));
        }
        p.sendMessage(msg.get("fb.help-footer"));
    }

    private String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }
}
