package com.fastbuilder.replay.npc;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Abstracao para o NPC do replay. Permite trocar a implementacao
 * (NMS direto, lib externa, etc) sem afetar o resto do sistema.
 */
public interface ReplayNPC {

    void addListener(Player player);
    void removeListener(Player player);
    void spawn();
    void setSkin(ReplaySkin skin);
    void remove();
    void setSneaking(boolean sneaking);
    void setLocation(Location location);
    Location getLocation();
    void setHolding(ItemStack stack);

    /** Entity ID enviado ao cliente (usado em cliques e camera espectador). */
    int getClientEntityId();
}
