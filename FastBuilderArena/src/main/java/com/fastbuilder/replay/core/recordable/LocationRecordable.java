package com.fastbuilder.replay.core.recordable;

import com.fastbuilder.replay.core.Recordable;
import com.fastbuilder.replay.core.Replay;
import com.fastbuilder.replay.core.ReplayPlayback;
import com.fastbuilder.replay.npc.ReplayNPC;
import org.bukkit.Location;

public class LocationRecordable implements Recordable {

    private final int entityId;
    private Location location;

    public LocationRecordable(int entityId, Location location) {
        this.entityId = entityId;
        this.location = location;
    }

    @Override
    public void onRecord(Replay replay) {
        location = location.clone().subtract(replay.getOrigin());
    }

    @Override
    public void play(ReplayPlayback playback) {
        ReplayNPC npc = playback.getNPC(entityId);
        if (npc == null) return;
        Location shifted = location.clone();
        shifted.setWorld(playback.getOrigin().getWorld());
        npc.setLocation(shifted.add(playback.getOrigin()));
    }
}
