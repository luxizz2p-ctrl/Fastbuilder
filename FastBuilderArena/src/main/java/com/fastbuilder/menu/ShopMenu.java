package com.fastbuilder.menu;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.utils.Messages;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("deprecation")
public class ShopMenu {

    private final FastBuilderArena plugin;
    private final Messages msg;

    public ShopMenu(FastBuilderArena plugin) {
        this.plugin = plugin;
        this.msg = plugin.getMessages();
    }

    public String getMainTitle() {
        return msg.get("menu-gui.main-title");
    }

    public String getShopTitlePrefix() {
        return msg.get("menu-gui.shop-title");
    }

    public void openMain(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, getMainTitle());

        inv.setItem(11, makeItem(Material.CHEST, 0,
                msg.get("menu-gui.shop-name"),
                msg.get("menu-gui.shop-lore")));

        inv.setItem(13, makeItem(Material.BARRIER, 0,
                msg.get("menu-gui.reset-pb-name"),
                msg.get("menu-gui.reset-pb-lore-1"),
                msg.get("menu-gui.reset-pb-lore-2")));

        inv.setItem(15, makeItem(Material.REDSTONE, 0,
                msg.get("menu-gui.close-name"),
                msg.get("menu-gui.close-lore")));

        ItemStack glass = makeItem(Material.STAINED_GLASS_PANE, 15, "&r", "");
        for (int i = 0; i < 27; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }

        player.openInventory(inv);
    }

    public void openShop(Player player, int page) {
        ConfigurationSection blocks = plugin.getConfig().getConfigurationSection("blocks");
        if (blocks == null) {
            msg.send(player, "shop.no-blocks");
            return;
        }

        List<String> keys = new ArrayList<>(blocks.getKeys(false));
        int totalBlocks = keys.size();
        int perPage = 45;
        int totalPages = (int) Math.ceil(totalBlocks / (double) perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        Inventory inv = Bukkit.createInventory(null, 54,
                getShopTitlePrefix() + " \u00A78(" + (page + 1) + "/" + totalPages + ")");

        int start = page * perPage;
        int end = Math.min(start + perPage, totalBlocks);
        int slot = 0;
        for (int i = start; i < end; i++) {
            String key = keys.get(i);
            ConfigurationSection sec = blocks.getConfigurationSection(key);
            if (sec == null) { slot++; continue; }

            String itemStr = sec.getString("item", "SANDSTONE:0");
            int price = sec.getInt("price", 0);
            String permissionUse = sec.getString("permission_use", null);
            String permission = sec.getString("permission", null);

            boolean hasAccess = (permission == null || player.hasPermission(permission));
            boolean canUse = (permissionUse == null || player.hasPermission(permissionUse));

            String[] parts = itemStr.split(":");
            Material mat;
            byte data = 0;
            try {
                mat = Material.valueOf(parts[0]);
                if (parts.length > 1) data = Byte.parseByte(parts[1]);
            } catch (Exception e) {
                slot++;
                continue;
            }

            ItemStack item = new ItemStack(mat, 1, (short) 0, data);
            ItemMeta meta = item.getItemMeta();
            if (meta == null) { slot++; continue; }

            String displayName;
            List<String> lore = new ArrayList<>();

            if (!hasAccess) {
                displayName = Utils.color("&c&l" + formatMaterialName(mat, data));
                lore.add(msg.get("shop.locked-lore"));
                meta.setDisplayName(displayName);
                meta.setLore(lore);
                item.setItemMeta(meta);
                ItemStack locked = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 14);
                ItemMeta lm = locked.getItemMeta();
                lm.setDisplayName(displayName);
                lm.setLore(lore);
                locked.setItemMeta(lm);
                inv.setItem(slot, locked);
                slot++;
                continue;
            }

            boolean owned = canUse;
            displayName = Utils.color("&f" + formatMaterialName(mat, data));

            if (price == 0 || owned) {
                lore.add(msg.get("shop.free-lore"));
                lore.add("");
                lore.add(msg.get("shop.select-lore"));
            } else {
                lore.add(msg.format("shop.price-lore", "%price%", String.valueOf(price)));
                lore.add("");
                lore.add(msg.get("shop.buy-lore"));
            }

            meta.setDisplayName(displayName);
            meta.setLore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            slot++;
        }

        ItemStack glass = makeItem(Material.STAINED_GLASS_PANE, 15, "&r", "");
        for (int i = 45; i < 54; i++) inv.setItem(i, glass);

        if (page > 0) {
            inv.setItem(45, makeItem(Material.ARROW, 0,
                    msg.get("menu-gui.prev-page"),
                    msg.format("menu-gui.prev-page-lore", "%page%", String.valueOf(page))));
        }

        inv.setItem(49, makeItem(Material.BARRIER, 0,
                msg.get("menu-gui.back-name"),
                msg.get("menu-gui.back-lore")));

        if (page < totalPages - 1) {
            inv.setItem(53, makeItem(Material.ARROW, 0,
                    msg.get("menu-gui.next-page"),
                    msg.format("menu-gui.next-page-lore", "%page%", String.valueOf(page + 2))));
        }

        player.openInventory(inv);
    }

    public boolean isMainMenu(String title) {
        return title.equals(getMainTitle());
    }

    public boolean isShopMenu(String title) {
        return title.startsWith(getShopTitlePrefix());
    }

    public static int getShopPage(String title) {
        try {
            String part = title.substring(title.lastIndexOf('(') + 1, title.lastIndexOf('/'));
            return Integer.parseInt(part.trim()) - 1;
        } catch (Exception e) {
            return 0;
        }
    }

    private String formatMaterialName(Material mat, byte data) {
        String name = mat.name().replace("_", " ");
        if (mat == Material.WOOL || mat == Material.STAINED_GLASS || mat == Material.STAINED_CLAY) {
            name = getColorName(data) + " " + name;
        }
        return name;
    }

    private String getColorName(byte data) {
        switch (data) {
            case 0: return "White";
            case 1: return "Orange";
            case 2: return "Magenta";
            case 3: return "Light Blue";
            case 4: return "Yellow";
            case 5: return "Lime";
            case 6: return "Pink";
            case 7: return "Gray";
            case 8: return "Light Gray";
            case 9: return "Cyan";
            case 10: return "Purple";
            case 11: return "Blue";
            case 12: return "Brown";
            case 13: return "Green";
            case 14: return "Red";
            case 15: return "Black";
            default: return "";
        }
    }

    private ItemStack makeItem(Material mat, int data, String name, String... loreLines) {
        ItemStack item = new ItemStack(mat, 1, (short) data);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(name.startsWith("&") ? Utils.color(name) : name);
        if (loreLines.length > 0 && !loreLines[0].isEmpty()) {
            List<String> lore = new ArrayList<>();
            for (String l : loreLines) lore.add(l.startsWith("&") ? Utils.color(l) : l);
            meta.setLore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }
}
