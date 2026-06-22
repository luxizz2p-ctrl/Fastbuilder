package com.fastbuilder.replay.core;

/**
 * Algo que pode ser gravado e reproduzido num replay.
 */
public interface Recordable {

    /** Chamado quando o recordable e adicionado ao replay (ajustar posicoes relativas, etc) */
    default void onRecord(Replay replay) {}

    /** Chamado durante a reproducao, no tick correspondente */
    void play(ReplayPlayback playback);
}
