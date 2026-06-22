package com.fastbuilder.utils;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("deprecation")
public class HotbarItems {

    private HotbarItems() {}

    public static int getBlockSlot(JavaPlugin plugin) {
        return plugin.getConfig().getInt("hotbar.block-slot", 0);
    }

    public static int getPickaxeSlot(JavaPlugin plugin) {
        return plugin.getConfig().getInt("hotbar.pickaxe-slot", 1);
    }

    public static int getSlot(JavaPlugin plugin, String path) {
        return plugin.getConfig().getInt(path + ".slot", 0);
    }

    public static ItemStack create(JavaPlugin plugin, String path) {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection(path);
        if (sec == null) return new ItemStack(Material.STONE);

        Material mat = Material.valueOf(sec.getString("material", "STONE"));
        int data = sec.getInt("data", 0);
        ItemStack item = new ItemStack(mat, 1, (short) data);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Utils.color(sec.getString("name", "&fItem")));
            List<String> lore = new ArrayList<>();
            for (String line : sec.getStringList("lore")) {
                lore.add(Utils.color(line));
            }
            if (!lore.isEmpty()) meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static ItemStack createUnbreakablePickaxe(JavaPlugin plugin) {
        ItemStack pick = new ItemStack(Material.DIAMOND_PICKAXE);
        pick.addUnsafeEnchantment(Enchantment.DIG_SPEED, 10);
        pick.addUnsafeEnchantment(Enchantment.DURABILITY, 10);
        return setUnbreakable(pick);
    }

    public static void giveArenaHotbar(JavaPlugin plugin, Player player, Material block, byte data) {
        player.getInventory().clear();

        player.getInventory().setItem(getBlockSlot(plugin),
                new ItemStack(block, 64, (short) 0, data));

        player.getInventory().setItem(getPickaxeSlot(plugin),
                createUnbreakablePickaxe(plugin));

        player.getInventory().setItem(getSlot(plugin, "hotbar.islands"),
                create(plugin, "hotbar.islands"));

        player.getInventory().setItem(getSlot(plugin, "hotbar.replays"),
                create(plugin, "hotbar.replays"));

        player.getInventory().setItem(getSlot(plugin, "hotbar.menu"),
                create(plugin, "hotbar.menu"));

        player.updateInventory();
    }

    public static void giveReplayControls(JavaPlugin plugin, Player player) {
        player.getInventory().clear();

        player.getInventory().setItem(getSlot(plugin, "replay-hotbar.step-back"),
                create(plugin, "replay-hotbar.step-back"));

        player.getInventory().setItem(getSlot(plugin, "replay-hotbar.pause"),
                create(plugin, "replay-hotbar.pause"));

        player.getInventory().setItem(getSlot(plugin, "replay-hotbar.step-forward"),
                create(plugin, "replay-hotbar.step-forward"));

        player.getInventory().setItem(getSlot(plugin, "replay-hotbar.exit"),
                create(plugin, "replay-hotbar.exit"));

        player.updateInventory();
    }

    public static int getReplayControlSlot(JavaPlugin plugin, String key) {
        return getSlot(plugin, "replay-hotbar." + key);
    }

    private static ItemStack setUnbreakable(ItemStack item) {
        try {
            String v = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
            Class<?> craft = Class.forName("org.bukkit.craftbukkit." + v + ".inventory.CraftItemStack");
            Class<?> nmsIs = Class.forName("net.minecraft.server." + v + ".ItemStack");
            Class<?> nbtC  = Class.forName("net.minecraft.server." + v + ".NBTTagCompound");
            Object nms = craft.getMethod("asNMSCopy", ItemStack.class).invoke(null, item);
            Object tag = nms.getClass().getMethod("getTag").invoke(nms);
            if (tag == null) tag = nbtC.newInstance();
            nbtC.getMethod("setBoolean", String.class, boolean.class).invoke(tag, "Unbreakable", true);
            nms.getClass().getMethod("setTag", nbtC).invoke(nms, tag);
            return (ItemStack) craft.getMethod("asCraftMirror", nmsIs).invoke(null, nms);
        } catch (Exception e) {
            return item;
        }
    }
}
