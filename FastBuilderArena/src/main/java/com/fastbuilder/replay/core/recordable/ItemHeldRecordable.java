package com.fastbuilder.replay.core.recordable;

import com.fastbuilder.replay.core.Recordable;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.replay.npc.ReplayNPC;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class ItemHeldRecordable implements Recordable {

    private final int entityId;
    private final Material material;
    private final byte data;

    public ItemHeldRecordable(int entityId, Material material, byte data) {
        this.entityId = entityId;
        this.material = material;
        this.data = data;
    }

    @Override
    public void play(ReplayPlayback playback) {
        ReplayNPC npc = playback.getNPC(entityId);
        if (npc == null) return;
        npc.setHolding(material == Material.AIR ? null : new ItemStack(material, 1, (short) 0, data));
    }
}
