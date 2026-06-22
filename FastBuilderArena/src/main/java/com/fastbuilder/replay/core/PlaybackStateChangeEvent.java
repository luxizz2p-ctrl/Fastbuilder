package com.fastbuilder.replay.core;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Chamado quando o estado (PLAYING/PAUSED/STOPPED) de um ReplayPlayback muda */
public class PlaybackStateChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final ReplayPlayback playback;
    private final ReplayPlayback.State oldState;
    private final ReplayPlayback.State newState;

    public PlaybackStateChangeEvent(ReplayPlayback playback, ReplayPlayback.State oldState, ReplayPlayback.State newState) {
        this.playback = playback;
        this.oldState = oldState;
        this.newState = newState;
    }

    public ReplayPlayback getPlayback()        { return playback; }
    public ReplayPlayback.State getOldState()  { return oldState; }
    public ReplayPlayback.State getNewState()  { return newState; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
