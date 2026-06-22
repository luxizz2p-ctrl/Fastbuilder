package com.fastbuilder.listeners;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.recordable.BlockRecordable;
import com.fastbuilder.utils.HotbarItems;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

@SuppressWarnings("deprecation")
public class BlockPlaceListener implements Listener {

    private final FastBuilderArena plugin;

    public BlockPlaceListener(FastBuilderArena plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;

        PlayerSession session = plugin.getSessionManager().get(player.getUniqueId());
        if (session == null) return;
        if (session.isResetting()) { event.setCancelled(true); return; }

        Block block = event.getBlockPlaced();
        Location loc = block.getLocation();

        // Apenas o bloco selecionado
        if (block.getType() != session.getSelectedBlock()
                || block.getData() != session.getSelectedData()) {
            event.setCancelled(true);
            return;
        }

        // Dentro da largura global a partir do spawn da ilha
        int halfWidth = plugin.getConfig().getInt("global-width", 4);
        Location spawn = session.getSpawn();
        if (spawn != null && !Utils.isInWidth(loc, spawn, halfWidth)) {
            event.setCancelled(true);
            player.sendMessage(plugin.getMessages().get("gameplay.out-of-arena"));
            return;
        }

        session.addBlock(loc);

        // Inicia gravacao do replay no primeiro bloco
        if (!session.isRunning()) {
            session.startTimer();
            if (spawn != null) plugin.getReplayManager().startRecording(player, spawn);
        }

        // Grava o bloco colocado no replay ativo (se houver)
        Replay replay = plugin.getReplayManager().getRecording(player.getUniqueId());
        if (replay != null && replay.isRecording()) {
            replay.record(new BlockRecordable(loc, block.getType(), block.getData(), false));
        }

        // Repoe bloco no proximo tick
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            ItemStack cur = player.getInventory().getItem(HotbarItems.getBlockSlot(plugin));
            if (cur == null || cur.getType() != session.getSelectedBlock() || cur.getAmount() < 64) {
                player.getInventory().setItem(HotbarItems.getBlockSlot(plugin),
                    new ItemStack(session.getSelectedBlock(), 64, (short)0, session.getSelectedData()));
                player.updateInventory();
            }
        });
    }
}
