package com.fastbuilder.utils;

import org.bukkit.Bukkit;

import java.lang.reflect.Field;

/**
 * Acessa o contador global de ticks do servidor (MinecraftServer.currentTick),
 * igual ao plugin original. Cada tick = 0.05s (1/20 segundo, 20 TPS).
 */
public class TickUtils {

    private static Field tickField;

    static {
        try {
            String ver = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
            Class<?> msClass = Class.forName("net.minecraft.server." + ver + ".MinecraftServer");
            tickField = msClass.getField("currentTick");
        } catch (Exception e) {
            tickField = null;
        }
    }

    /**
     * Retorna MinecraftServer.currentTick. Se a reflexao falhar (versao
     * incompativel), usa fallback baseado em currentTimeMillis/50.
     */
    public static int getCurrentTick() {
        try {
            if (tickField != null) return tickField.getInt(null);
        } catch (Exception ignored) {}
        return (int) (System.currentTimeMillis() / 50L);
    }
}
