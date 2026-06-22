package com.fastbuilder.replay.menu;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.utils.HotbarItems;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class ReplayMenuListener implements Listener {

    private final FastBuilderArena plugin;
    private final ReplayBookMenu bookMenu;

    public ReplayMenuListener(FastBuilderArena plugin) {
        this.plugin = plugin;
        this.bookMenu = new ReplayBookMenu(plugin);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();

        if (plugin.getReplayManager().isWatching(player.getUniqueId())) {
            event.setCancelled(true);
            ReplayController.handleControl(plugin, player, player.getInventory().getHeldItemSlot());
            return;
        }

        int replaysSlot = HotbarItems.getSlot(plugin, "hotbar.replays");
        if (player.getInventory().getHeldItemSlot() == replaysSlot) {
            ItemStack hand = player.getItemInHand();
            if (hand != null && hand.getType() == Material.BOOK) {
                if (plugin.getSessionManager().get(player.getUniqueId()) != null) {
                    event.setCancelled(true);
                    bookMenu.open(player);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        if (!event.getInventory().getTitle().equals(bookMenu.getTitle())) return;
        event.setCancelled(true);
        bookMenu.handleClick(player, event.getSlot());
    }
}
