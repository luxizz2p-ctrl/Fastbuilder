package com.fastbuilder.replay.core;

import com.fastbuilder.replay.npc.ReplaySkin;

/**
 * Informacoes de uma entidade (jogador) gravada no replay.
 */
public class EntityInfo {

    private final String name;
    private final ReplaySkin skin;

    public EntityInfo(String name, ReplaySkin skin) {
        this.name = name;
        this.skin = skin;
    }

    public String getName() { return name; }
    public ReplaySkin getSkin() { return skin; }
    public boolean hasSkin() { return skin != null; }
}
