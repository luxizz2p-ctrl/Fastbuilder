package com.fastbuilder.replay.npc;

import com.fastbuilder.replay.utils.NMS;
import com.mojang.authlib.properties.Property;
import org.bukkit.entity.Player;

import java.util.Iterator;

/**
 * Guarda o value/signature da skin de um jogador para aplicar no NPC.
 */
public class ReplaySkin {

    public static ReplaySkin from(Player player) {
        Iterator<Property> it = NMS.getHandle(player).getProfile().getProperties().get("textures").iterator();
        if (!it.hasNext()) return null;
        Property tex = it.next();
        return new ReplaySkin(tex.getValue(), tex.getSignature());
    }

    private final String value;
    private final String signature;

    public ReplaySkin(String value, String signature) {
        this.value = value;
        this.signature = signature;
    }

    public String getValue() { return value; }
    public String getSignature() { return signature; }
}
