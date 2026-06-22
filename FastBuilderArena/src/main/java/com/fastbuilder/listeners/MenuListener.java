package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.ArenaData;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.menu.ShopMenu;
import com.fastbuilder.utils.HotbarItems;
import com.fastbuilder.utils.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Location;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@SuppressWarnings("deprecation")
public class MenuListener implements Listener {

    private final FastBuilderArena plugin;
    private final ShopMenu shopMenu;
    private final Messages msg;

    public MenuListener(FastBuilderArena plugin) {
        this.plugin  = plugin;
        this.shopMenu = new ShopMenu(plugin);
        this.msg = plugin.getMessages();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null) return;

        ItemStack hand = player.getItemInHand();
        if (hand == null) return;

        int slot = player.getInventory().getHeldItemSlot();
        int islandsSlot = HotbarItems.getSlot(plugin, "hotbar.islands");
        int menuSlot = HotbarItems.getSlot(plugin, "hotbar.menu");

        if (hand.getType() == Material.FIREWORK_CHARGE && slot == islandsSlot) {
            event.setCancelled(true);
            openIslandPanel(player, session.getArena());
            return;
        }

        if (hand.getType() == Material.EMERALD && slot == menuSlot) {
            event.setCancelled(true);
            shopMenu.openMain(player);
        }
    }

    private void openIslandPanel(Player player, ArenaData arena) {
        int count = arena.getIslandCount();
        int size = Math.max(9, (int) (Math.ceil(count / 9.0)) * 9);
        if (size > 54) size = 54;

        Inventory inv = Bukkit.createInventory(null, size, msg.get("islands-gui.title"));

        for (int i = 0; i < count && i < size; i++) {
            UUID occupant = plugin.getSessionManager().getPlayerOnIsland(arena.getName(), i);

            ItemStack item;
            if (occupant == null) {
                item = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 14);
                ItemMeta m = item.getItemMeta();
                m.setDisplayName(msg.format("islands-gui.free", "%island%", String.valueOf(i + 1)));
                item.setItemMeta(m);
            } else {
                Player occ = Bukkit.getPlayer(occupant);
                String name = occ != null ? occ.getName() : occupant.toString();
                item = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
                SkullMeta sm = (SkullMeta) item.getItemMeta();
                sm.setDisplayName(msg.format("islands-gui.occupied",
                        "%island%", String.valueOf(i + 1), "%player%", name));
                if (occ != null) sm.setOwner(name);
                List<String> lore = new ArrayList<>();
                lore.add(msg.format("islands-gui.occupied-lore", "%player%", name));
                sm.setLore(lore);
                item.setItemMeta(sm);
            }
            inv.setItem(i, item);
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        String title = event.getInventory().getTitle();

        if (title.equals(msg.get("islands-gui.title"))) {
            event.setCancelled(true);
            handleIslandPanel(player, event.getSlot());
            return;
        }
        if (shopMenu.isMainMenu(title)) {
            event.setCancelled(true);
            handleMain(player, event.getSlot());
            return;
        }
        if (shopMenu.isShopMenu(title)) {
            event.setCancelled(true);
            handleShop(player, event.getSlot(), title);
        }
    }

    private void handleIslandPanel(Player player, int slot) {
        if (slot < 0) return;
        PlayerSession current = plugin.getSessionManager().get(player.getUniqueId());
        if (current == null) return;

        ArenaData arena = current.getArena();
        if (slot >= arena.getIslandCount()) return;

        UUID occupant = plugin.getSessionManager().getPlayerOnIsland(arena.getName(), slot);
        if (occupant != null && !occupant.equals(player.getUniqueId())) {
            msg.send(player, "arena.island-occupied");
            return;
        }

        if (current.getIslandIndex() == slot) {
            player.closeInventory();
            return;
        }

        player.closeInventory();

        current.setResetting(true);
        current.stopTimer();
        for (Location loc : current.getPlacedBlocks())
            if (loc.getBlock().getType() != Material.AIR)
                loc.getBlock().setType(Material.AIR);
        plugin.getSessionManager().remove(player.getUniqueId());

        plugin.getSessionManager().create(player.getUniqueId(), arena, slot);
        PlayerSession newSession = plugin.getSessionManager().get(player.getUniqueId());

        newSession.setSelectedBlock(current.getSelectedBlock(), current.getSelectedData());

        Location spawn = arena.getSpawn(slot);
        if (spawn != null) {
            player.teleport(spawn);
            PlayerMoveListener.giveItems(plugin, player, newSession.getSelectedBlock(), newSession.getSelectedData());
            plugin.getScoreboardManager().createScoreboard(player);
            msg.sendPrefixed(player, "arena.island-switched", "%island%", String.valueOf(slot + 1));
        }
    }

    private void handleMain(Player player, int slot) {
        switch (slot) {
            case 11:
                shopMenu.openShop(player, 0);
                break;
            case 13:
                PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
                if (session == null) { player.closeInventory(); return; }
                plugin.getScoreboardManager().resetPb(player.getUniqueId(), session.getArena().getName());
                player.closeInventory();
                msg.sendPrefixed(player, "shop.pb-reset");
                break;
            case 15:
                player.closeInventory();
                break;
        }
    }

    private void handleShop(Player player, int slot, String title) {
        int page = ShopMenu.getShopPage(title);
        if (slot == 45) { shopMenu.openShop(player, page - 1); return; }
        if (slot == 49) { shopMenu.openMain(player); return; }
        if (slot == 53) { shopMenu.openShop(player, page + 1); return; }
        if (slot >= 45) return;

        int blockIndex = page * 45 + slot;
        ConfigurationSection blocks = plugin.getConfig().getConfigurationSection("blocks");
        if (blocks == null) return;
        List<String> keys = new ArrayList<>(blocks.getKeys(false));
        if (blockIndex >= keys.size()) return;

        ConfigurationSection sec = blocks.getConfigurationSection(keys.get(blockIndex));
        if (sec == null) return;

        String perm    = sec.getString("permission", null);
        String permUse = sec.getString("permission_use", null);
        if (perm != null && !player.hasPermission(perm)) {
            msg.send(player, "shop.no-access");
            return;
        }
        if (permUse != null && !player.hasPermission(permUse)) {
            msg.send(player, "shop.must-buy");
            return;
        }

        String[] parts = sec.getString("item", "SANDSTONE:0").split(":");
        Material mat;
        byte data = 0;
        try {
            mat = Material.valueOf(parts[0]);
            if (parts.length > 1) data = Byte.parseByte(parts[1]);
        } catch (Exception e) {
            msg.send(player, "shop.invalid-block");
            return;
        }

        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null) { player.closeInventory(); return; }

        session.setSelectedBlock(mat, data);
        player.closeInventory();
        PlayerMoveListener.giveItems(plugin, player, mat, data);
        msg.sendPrefixed(player, "shop.block-selected");
    }
}
