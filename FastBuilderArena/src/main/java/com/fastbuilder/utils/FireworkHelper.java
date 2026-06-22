package com.fastbuilder.utils;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class FireworkHelper {

    /**
     * Lanca 5 fogos de artificio azuis (BALL_LARGE) consecutivos, detonando
     * forcadamente apos 20 ticks. Usado apenas para personal best.
     */
    public static void launchPersonalBest(Plugin plugin, Location origin) {
        Location loc = origin.clone().add(0.5, 0.1, 0.5);
        launchMultiple(plugin, loc.getWorld(), loc, 5, 10L);
    }

    private static void launchMultiple(Plugin plugin, World world, Location loc, int count, long intervalTicks) {
        new BukkitRunnable() {
            int fired = 0;
            @Override
            public void run() {
                if (fired >= count) { cancel(); return; }
                launchBlueFirework(plugin, world, loc);
                fired++;
            }
        }.runTaskTimer(plugin, 0L, intervalTicks);
    }

    private static void launchBlueFirework(Plugin plugin, World world, Location loc) {
        Firework firework = world.spawn(loc, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();

        FireworkEffect effect = FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(Color.BLUE)
                .withColor(Color.fromRGB(30, 144, 255))
                .withFade(Color.fromRGB(135, 206, 250))
                .withFade(Color.WHITE)
                .withTrail()
                .withFlicker()
                .build();

        meta.addEffect(effect);
        meta.setPower(1);
        firework.setFireworkMeta(meta);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (firework.isValid() && !firework.isDead()) forceDetonate(plugin, firework);
            }
        }.runTaskLater(plugin, 20L);
    }

    private static void forceDetonate(Plugin plugin, Firework firework) {
        try {
            Method getHandle = firework.getClass().getMethod("getHandle");
            Object nmsFirework = getHandle.invoke(firework);
            Class<?> nmsClass = nmsFirework.getClass();

            Field expectedLifespan = null;
            Field currentTick = null;

            for (Field field : nmsClass.getDeclaredFields()) {
                if (field.getType() == int.class) {
                    field.setAccessible(true);
                    String name = field.getName();
                    if (name.equals("expectedLifespan") || name.equals("b")) expectedLifespan = field;
                    else if (name.equals("ticksFlown") || name.equals("c")) currentTick = field;
                }
            }

            if (expectedLifespan != null && currentTick != null) {
                currentTick.set(nmsFirework, (int) expectedLifespan.get(nmsFirework));
            } else {
                for (Field field : nmsClass.getDeclaredFields()) {
                    if (field.getType() == int.class) {
                        field.setAccessible(true);
                        int val = (int) field.get(nmsFirework);
                        if (val > 0 && val < 200) field.set(nmsFirework, Integer.MAX_VALUE);
                    }
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Erro ao detonar fogo de artificio: " + ex.getMessage());
            firework.remove();
        }
    }

    /**
     * Toca um som para o jogador com configuracoes do config.
     */
    @SuppressWarnings("deprecation")
    public static void playSound(Player player, String enabledPath, String soundPath,
                                  String volumePath, String pitchPath,
                                  org.bukkit.configuration.file.FileConfiguration config) {
        if (!config.getBoolean(enabledPath, true)) return;
        String soundName = config.getString(soundPath, "NOTE_PLING");
        float volume = (float) config.getDouble(volumePath, 1.0);
        float pitch  = (float) config.getDouble(pitchPath, 1.0);
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            // Som invalido no config — ignora silenciosamente
        }
    }
}
