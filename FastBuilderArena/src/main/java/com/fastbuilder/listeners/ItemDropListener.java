package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;

public class ItemDropListener implements Listener {

    private final FastBuilderArena plugin;

    public ItemDropListener(FastBuilderArena plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.getSessionManager().get(event.getPlayer().getUniqueId()) != null)
            event.setCancelled(true);
    }
}
