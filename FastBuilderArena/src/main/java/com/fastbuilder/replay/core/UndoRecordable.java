package com.fastbuilder.replay.core;

/**
 * Recordable que pode ser desfeito (usado para reverter blocos ao sair do replay
 * e para o passo "voltar 1 tick").
 */
public interface UndoRecordable extends Recordable {
    void undo(ReplayPlayback playback);
}
