package com.fastbuilder.replay.core.recordable;

import com.fastbuilder.replay.core.EntityInfo;
import com.fastbuilder.replay.core.Recordable;
import com.fastbuilder.replay.core.ReplayPlayback;

public class EntityAddRecordable implements Recordable {

    private final int entityId;
    private final EntityInfo info;

    public EntityAddRecordable(int entityId, EntityInfo info) {
        this.entityId = entityId;
        this.info = info;
    }

    @Override
    public void play(ReplayPlayback playback) {
        if (playback.getNPC(entityId) == null) {
            playback.spawnNpc(entityId, info);
        }
    }
}
