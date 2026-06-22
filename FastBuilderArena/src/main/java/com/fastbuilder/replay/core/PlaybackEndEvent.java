package com.fastbuilder.replay.core;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Chamado quando um ReplayPlayback termina (chegou ao fim ou foi encerrado via end()) */
public class PlaybackEndEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final ReplayPlayback playback;

    public PlaybackEndEvent(ReplayPlayback playback) {
        this.playback = playback;
    }

    public ReplayPlayback getPlayback() { return playback; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
