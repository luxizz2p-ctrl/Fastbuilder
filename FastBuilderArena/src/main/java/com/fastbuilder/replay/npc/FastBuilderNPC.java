package com.fastbuilder.replay.npc;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Implementacao concreta de ReplayNPC usando nosso NPC (NMS direto).
 */
public class FastBuilderNPC implements ReplayNPC {

    private final NPC npc;
    private final org.bukkit.World world;

    private org.bukkit.plugin.Plugin plugin;

    public FastBuilderNPC(String name, org.bukkit.World world) {
        this.npc = new NPC(name, UUID.randomUUID());
        this.world = world;
        this.plugin = org.bukkit.Bukkit.getPluginManager().getPlugin("FastBuilderArena");
    }

    @Override
    public void addListener(Player player) { npc.addListener(player); }

    @Override
    public void removeListener(Player player) { npc.removeListener(player); }

    @Override
    public void spawn() {
        npc.spawn();
        // So remove da tab list depois de alguns ticks — o cliente precisa
        // de tempo para baixar/aplicar a textura da skin antes de sumir da lista.
        if (plugin != null) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, npc::hideFromTab, 20L);
        } else {
            npc.hideFromTab();
        }
    }

    @Override
    public void setSkin(ReplaySkin skin) { npc.setSkin(skin); }

    @Override
    public void remove() { npc.despawn(); }

    @Override
    public void setSneaking(boolean sneaking) { npc.setSneaking(sneaking); }

    @Override
    public void setLocation(Location location) {
        npc.setLocation(location);
        npc.updateLocation();
    }

    @Override
    public Location getLocation() { return npc.getLocation(world); }

    @Override
    public void setHolding(ItemStack stack) { npc.setItemInHand(stack); }

    @Override
    public int getClientEntityId() { return npc.getEntityId(); }

    public net.minecraft.server.v1_8_R3.EntityPlayer getNmsEntity() { return npc.getEntityPlayer(); }
}
