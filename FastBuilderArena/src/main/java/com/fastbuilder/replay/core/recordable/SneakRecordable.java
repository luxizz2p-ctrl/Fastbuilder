package com.fastbuilder.replay.core.recordable;

import com.fastbuilder.replay.core.Recordable;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.replay.npc.ReplayNPC;

public class SneakRecordable implements Recordable {

    private final int entityId;
    private final boolean sneaking;

    public SneakRecordable(int entityId, boolean sneaking) {
        this.entityId = entityId;
        this.sneaking = sneaking;
    }

    @Override
    public void play(ReplayPlayback playback) {
        ReplayNPC npc = playback.getNPC(entityId);
        if (npc == null) return;
        npc.setSneaking(sneaking);
    }
}
