package com.fastbuilder.replay.core.recordable;

import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.replay.core.UndoRecordable;
import com.fastbuilder.replay.utils.NMS;
import net.minecraft.server.v1_8_R3.Block;
import net.minecraft.server.v1_8_R3.PacketPlayOutNamedSoundEffect;
import net.minecraft.server.v1_8_R3.PacketPlayOutWorldEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Grava um bloco colocado/quebrado. Durante a reproducao, manda block changes
 * apenas client-side (nao altera o mundo real) para cada listener do replay.
 */
@SuppressWarnings("deprecation")
public class BlockRecordable implements UndoRecordable {

    private Location location;
    private final Material material;
    private final byte data;
    private final boolean isBroken;

    public BlockRecordable(Location location, Material material, byte data, boolean isBroken) {
        this.location = location;
        this.material = material;
        this.data = data;
        this.isBroken = isBroken;
    }

    @Override
    public void onRecord(Replay replay) {
        location = location.clone().subtract(replay.getOrigin());
    }

    @Override
    public void play(ReplayPlayback playback) {
        Location shifted = location.clone();
        shifted.setWorld(playback.getOrigin().getWorld());
        shifted.add(playback.getOrigin());

        for (Player player : playback.getListeners()) {
            if (isBroken) {
                NMS.updateBlock(player, shifted, Material.AIR, (byte) 0);
                try {
                    NMS.sendPacket(player, new PacketPlayOutWorldEvent(
                            2001, NMS.toNMS(shifted), NMS.getCombined(material, data), false));
                } catch (Exception ignored) {}
            } else {
                NMS.updateBlock(player, shifted, material, data);
                try {
                    Block.StepSound sound = Block.getById(material.getId()).stepSound;
                    NMS.sendPacket(player, new PacketPlayOutNamedSoundEffect(
                            sound.getPlaceSound(), shifted.getX(), shifted.getY(), shifted.getZ(),
                            (sound.getVolume1() + 1.0F) / 2.0F, sound.getVolume2() * 0.8F));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    public void undo(ReplayPlayback playback) {
        // Reverte para o estado real do mundo (o replay nunca altera blocos de verdade)
        Location shifted = location.clone();
        shifted.setWorld(playback.getOrigin().getWorld());
        shifted.add(playback.getOrigin());

        for (Player player : playback.getListeners()) {
            NMS.updateBlock(player, shifted, shifted.getBlock().getType(), shifted.getBlock().getData());
        }
    }
}
