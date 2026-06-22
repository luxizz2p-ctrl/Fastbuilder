package com.fastbuilder;

import com.fastbuilder.arena.ArenaManager;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.arena.SessionManager;
import com.fastbuilder.commands.ArenaCommand;
import com.fastbuilder.listeners.*;
import com.fastbuilder.replay.ReplaySneakListener;
import com.fastbuilder.replay.manager.ReplayManager;
import com.fastbuilder.replay.menu.ReplayMenuListener;
import com.fastbuilder.scoreboard.ScoreboardManager;
import com.fastbuilder.utils.Messages;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

public class FastBuilderArena extends JavaPlugin {

    private ArenaManager arenaManager;
    private SessionManager sessionManager;
    private ScoreboardManager scoreboardManager;
    private ReplayManager replayManager;
    private Messages messages;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);

        messages           = new Messages(this);
        arenaManager       = new ArenaManager(this);
        sessionManager     = new SessionManager();
        scoreboardManager  = new ScoreboardManager(this);
        replayManager      = new ReplayManager(this);

        getCommand("arena").setExecutor(new ArenaCommand(this));

        getServer().getPluginManager().registerEvents(new BlockPlaceListener(this), this);
        getServer().getPluginManager().registerEvents(new BlockBreakListener(this), this);
        getServer().getPluginManager().registerEvents(new PressurePlateListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerMoveListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerQuitListener(this), this);
        getServer().getPluginManager().registerEvents(new ItemDropListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new ReplayMenuListener(this), this);
        getServer().getPluginManager().registerEvents(new ReplaySneakListener(this), this);

        if (getConfig().getBoolean("scoreboard.enabled", true))
            scoreboardManager.startUpdateTask();

        getLogger().info("FastBuilderArena habilitado!");
    }

    @Override
    public void onDisable() {
        for (org.bukkit.entity.Player p : getServer().getOnlinePlayers())
            scoreboardManager.removeScoreboard(p);
        if (sessionManager != null)
            for (PlayerSession s : sessionManager.getAll())
                for (Location loc : s.getPlacedBlocks())
                    if (loc.getBlock().getType() != Material.AIR) loc.getBlock().setType(Material.AIR);
        if (replayManager != null) replayManager.shutdown();
        getLogger().info("FastBuilderArena desabilitado.");
    }

    public ArenaManager getArenaManager()           { return arenaManager; }
    public SessionManager getSessionManager()       { return sessionManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public ReplayManager getReplayManager()         { return replayManager; }
    public Messages getMessages()                 { return messages; }
}
