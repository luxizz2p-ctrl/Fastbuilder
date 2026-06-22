package com.fastbuilder.utils;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class Utils {

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static void sendTitle(Player player, String title, String subtitle,
                                  int fadeIn, int stay, int fadeOut) {
        try {
            String ver = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
            Class<?> cpClass   = Class.forName("org.bukkit.craftbukkit." + ver + ".entity.CraftPlayer");
            Class<?> pktClass  = Class.forName("net.minecraft.server." + ver + ".PacketPlayOutTitle");
            Class<?> enumClass = Class.forName("net.minecraft.server." + ver + ".PacketPlayOutTitle$EnumTitleAction");
            Class<?> chatClass = Class.forName("net.minecraft.server." + ver + ".IChatBaseComponent$ChatSerializer");

            Object handle = cpClass.getMethod("getHandle").invoke(player);
            Method serialize = chatClass.getMethod("a", String.class);

            // TIMES
            Constructor<?> timesC = pktClass.getConstructor(enumClass, Class.forName("net.minecraft.server." + ver + ".IChatBaseComponent"), int.class, int.class, int.class);
            Object timesEnum = Enum.valueOf((Class<Enum>) enumClass, "TIMES");
            sendPkt(handle, timesC.newInstance(timesEnum, null, fadeIn, stay, fadeOut));

            // SUBTITLE
            if (subtitle != null && !subtitle.isEmpty()) {
                Object subComp = serialize.invoke(null, "{\"text\":\"" + escJson(color(subtitle)) + "\"}");
                Constructor<?> subC = pktClass.getConstructor(enumClass, Class.forName("net.minecraft.server." + ver + ".IChatBaseComponent"));
                sendPkt(handle, subC.newInstance(Enum.valueOf((Class<Enum>) enumClass, "SUBTITLE"), subComp));
            }

            // TITLE
            Object titleComp = serialize.invoke(null, "{\"text\":\"" + escJson(color(title)) + "\"}");
            Constructor<?> titleC = pktClass.getConstructor(enumClass, Class.forName("net.minecraft.server." + ver + ".IChatBaseComponent"));
            sendPkt(handle, titleC.newInstance(Enum.valueOf((Class<Enum>) enumClass, "TITLE"), titleComp));

        } catch (Exception e) {
            player.sendMessage(color(title));
            if (subtitle != null && !subtitle.isEmpty()) player.sendMessage(color(subtitle));
        }
    }

    private static String escJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void sendPkt(Object handle, Object pkt) throws Exception {
        String ver = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        Field conn = null;
        try { conn = handle.getClass().getField("playerConnection"); }
        catch (NoSuchFieldException e) { conn = handle.getClass().getSuperclass().getField("playerConnection"); }
        Class<?> pktBase = Class.forName("net.minecraft.server." + ver + ".Packet");
        conn.get(handle).getClass().getMethod("sendPacket", pktBase).invoke(conn.get(handle), pkt);
    }

    /** Verifica se loc esta dentro do cuboide pos1-pos2 */
    public static boolean isInRegion(Location loc, Location pos1, Location pos2) {
        if (pos1 == null || pos2 == null) return false;
        if (!loc.getWorld().getName().equals(pos1.getWorld().getName())) return false;
        double minX = Math.min(pos1.getX(), pos2.getX()), maxX = Math.max(pos1.getX(), pos2.getX()) + 1;
        double minY = Math.min(pos1.getY(), pos2.getY()), maxY = Math.max(pos1.getY(), pos2.getY()) + 1;
        double minZ = Math.min(pos1.getZ(), pos2.getZ()), maxZ = Math.max(pos1.getZ(), pos2.getZ()) + 1;
        return loc.getX() >= minX && loc.getX() <= maxX
            && loc.getY() >= minY && loc.getY() <= maxY
            && loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    /**
     * Verifica se loc esta dentro da largura global a partir de um spawn.
     * halfWidth = metade da largura (ex: 4 significa -4 a +4 em X e Z).
     */
    public static boolean isInWidth(Location loc, Location spawn, int halfWidth) {
        if (spawn == null) return false;
        if (!loc.getWorld().getName().equals(spawn.getWorld().getName())) return false;
        // SO eixo X — a ponte vai em Z entao Z e livre
        double dx = Math.abs(loc.getX() - spawn.getX());
        return dx <= halfWidth;
    }

    /** Envia uma mensagem na action bar (acima da hotbar) usando NMS direto. */
    public static void sendActionBar(Player player, String message) {
        try {
            net.minecraft.server.v1_8_R3.IChatBaseComponent comp =
                    net.minecraft.server.v1_8_R3.IChatBaseComponent.ChatSerializer.a(
                            "{\"text\":\"" + message.replace("\"", "\\\"") + "\"}");
            net.minecraft.server.v1_8_R3.PacketPlayOutChat pkt =
                    new net.minecraft.server.v1_8_R3.PacketPlayOutChat(comp, (byte) 2);
            ((org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer) player)
                    .getHandle().playerConnection.sendPacket(pkt);
        } catch (Exception ignored) {}
    }
}
