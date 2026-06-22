package com.fastbuilder.replay.menu;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.utils.Messages;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@SuppressWarnings("deprecation")
public class ReplayBookMenu {

    private final FastBuilderArena plugin;
    private final Messages msg;

    public ReplayBookMenu(FastBuilderArena plugin) {
        this.plugin = plugin;
        this.msg = plugin.getMessages();
    }

    public String getTitle() {
        return msg.get("replay.book-title");
    }

    public void open(Player player) {
        UUID uuid = player.getUniqueId();
        com.fastbuilder.replay.manager.ReplayManager rm = plugin.getReplayManager();

        Inventory inv = Bukkit.createInventory(null, 27, getTitle());

        if (rm.hasLastRun(uuid)) {
            Replay run = rm.getLastRun(uuid);
            String time = fmt(run.getLength());
            inv.setItem(11, makeItem(Material.PAPER, 0,
                    msg.format("replay.last-run-name", "%time%", time),
                    msg.get("replay.last-run-lore")));
        } else {
            inv.setItem(11, makeItem(Material.STAINED_GLASS_PANE, 14,
                    msg.get("replay.last-run-empty-name"),
                    msg.get("replay.last-run-empty-lore")));
        }

        if (rm.hasLastScore(uuid)) {
            Replay score = rm.getLastScore(uuid);
            String time = fmt(score.getLength());
            inv.setItem(13, makeItem(Material.EMERALD, 0,
                    msg.format("replay.last-score-name", "%time%", time),
                    msg.get("replay.last-score-lore")));
        } else {
            inv.setItem(13, makeItem(Material.STAINED_GLASS_PANE, 14,
                    msg.get("replay.last-score-empty-name"),
                    msg.get("replay.last-score-empty-lore")));
        }

        inv.setItem(15, makeItem(Material.BARRIER, 0,
                msg.get("replay.book-close-name"),
                msg.get("replay.book-close-lore")));

        ItemStack glass = makeItem(Material.STAINED_GLASS_PANE, 7, "&r");
        for (int i = 0; i < 27; i++)
            if (inv.getItem(i) == null) inv.setItem(i, glass);

        player.openInventory(inv);
    }

    public void handleClick(Player player, int slot) {
        com.fastbuilder.replay.manager.ReplayManager rm = plugin.getReplayManager();
        UUID uuid = player.getUniqueId();

        switch (slot) {
            case 11:
                if (!rm.hasLastRun(uuid)) return;
                player.closeInventory();
                ReplayController.start(plugin, player, rm.getLastRun(uuid));
                break;
            case 13:
                if (!rm.hasLastScore(uuid)) return;
                player.closeInventory();
                ReplayController.start(plugin, player, rm.getLastScore(uuid));
                break;
            case 15:
                player.closeInventory();
                break;
        }
    }

    private String fmt(int ticks) {
        return String.format("%.3f", ticks * 0.05) + "s";
    }

    private ItemStack makeItem(Material mat, int data, String name, String... lore) {
        ItemStack item = new ItemStack(mat, 1, (short) data);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(name.startsWith("&") ? Utils.color(name) : name);
        List<String> l = new ArrayList<>();
        for (String s : lore) l.add(s.startsWith("&") ? Utils.color(s) : s);
        meta.setLore(l);
        item.setItemMeta(meta);
        return item;
    }
}
