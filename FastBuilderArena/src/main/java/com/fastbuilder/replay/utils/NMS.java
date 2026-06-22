package com.fastbuilder.replay.utils;

import net.minecraft.server.v1_8_R3.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;

/**
 * Utilitarios NMS para o sistema de replay.
 * Baseado na ReplayAPI de hi12167pies / speedcubingLib (top.speedcubing.lib).
 * Usa imports NMS diretos (v1_8_R3) -- requer a dependencia "spigot" completa no pom.xml,
 * nao apenas "spigot-api".
 */
@SuppressWarnings("deprecation")
public class NMS {

    public static BlockPosition toNMS(Location location) {
        return new BlockPosition(location.getX(), location.getY(), location.getZ());
    }

    public static void sendPacket(Player player, Packet<?> packet) {
        getHandle(player).playerConnection.sendPacket(packet);
    }

    public static EntityPlayer getHandle(Player player) {
        return ((CraftPlayer) player).getHandle();
    }

    public static int getCombined(Material material, byte data) {
        if (data == 0) return material.getId();
        return material.getId() + (data << 12);
    }

    public static IBlockData getIBlockData(Material material, byte data) {
        return Block.getByCombinedId(getCombined(material, data));
    }

    /** Envia um block change apenas para um jogador (nao altera o mundo de fato) */
    public static void updateBlock(Player player, Location location, Material material, byte data) {
        World world = ((CraftWorld) player.getWorld()).getHandle();
        PacketPlayOutBlockChange packet = new PacketPlayOutBlockChange(world, toNMS(location));
        packet.block = getIBlockData(material, data);
        sendPacket(player, packet);
    }

    /** Coloca a camera do jogador dentro de uma entidade (modo espectador). */
    public static void setCameraTarget(Player player, Entity entity) {
        sendPacket(player, new PacketPlayOutCamera(entity));
    }

    /** Restaura a camera do jogador para a propria entidade. */
    public static void resetCamera(Player player) {
        setCameraTarget(player, getHandle(player));
    }
}
