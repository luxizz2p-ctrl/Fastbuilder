package com.fastbuilder.replay.npc;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.PacketPlayInUseEntity;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Injeta um handler no canal Netty do jogador para interceptar
 * PacketPlayInUseEntity (clique esquerdo/direito em entidade) e
 * detectar quando o alvo e um dos nossos NPCs fake.
 *
 * Necessario porque o Bukkit so dispara PlayerInteractEntityEvent
 * para entidades realmente registradas no World — nosso NPC fake
 * nunca e adicionado la, entao precisamos ler o pacote bruto.
 */
@SuppressWarnings("unchecked")
public class NPCClickListener {

    private static final String HANDLER_NAME = "fastbuilder_npc_click";

    /**
     * Registra a interceptacao de clique para um jogador.
     * onClick recebe (Player quemClicou, int entityIdClicado).
     */
    public static void inject(Plugin plugin, Player player, BiConsumer<Player, Integer> onClick) {
        try {
            EntityPlayer nmsPlayer = ((CraftPlayer) player).getHandle();
            Channel channel = getChannel(nmsPlayer);
            if (channel == null) return;

            // Remove handler antigo se existir (evita duplicar em re-injecoes)
            if (channel.pipeline().get(HANDLER_NAME) != null) {
                channel.pipeline().remove(HANDLER_NAME);
            }

            channel.pipeline().addBefore("packet_handler", HANDLER_NAME, new ChannelDuplexHandler() {
                @Override
                public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    if (msg instanceof PacketPlayInUseEntity) {
                        try {
                            int entityId = extractEntityId((PacketPlayInUseEntity) msg);
                            if (entityId >= 0) {
                                // Roda no main thread (handlers de rede rodam fora dele)
                                Bukkit.getScheduler().runTask(plugin, () -> onClick.accept(player, entityId));
                            }
                        } catch (Exception ignored) {}
                    }
                    super.channelRead(ctx, msg);
                }
            });
        } catch (Exception e) {
            plugin.getLogger().warning("[Replay] Falha ao injetar click listener: " + e.getMessage());
        }
    }

    /** Remove o handler injetado (chamar ao sair do replay) */
    public static void uninject(Player player) {
        try {
            EntityPlayer nmsPlayer = ((CraftPlayer) player).getHandle();
            Channel channel = getChannel(nmsPlayer);
            if (channel != null && channel.pipeline().get(HANDLER_NAME) != null) {
                channel.pipeline().remove(HANDLER_NAME);
            }
        } catch (Exception ignored) {}
    }

    private static Channel getChannel(EntityPlayer nmsPlayer) throws Exception {
        Object networkManager = nmsPlayer.playerConnection.networkManager;
        Field channelField = findField(networkManager.getClass(), "channel", Channel.class);
        if (channelField == null) return null;
        channelField.setAccessible(true);
        return (Channel) channelField.get(networkManager);
    }

    private static Field findField(Class<?> clazz, String preferredName, Class<?> type) {
        try {
            Field f = clazz.getDeclaredField(preferredName);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException ignored) {}
        // Fallback: procura por tipo
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getType() == type) { f.setAccessible(true); return f; }
        }
        if (clazz.getSuperclass() != null) return findField(clazz.getSuperclass(), preferredName, type);
        return null;
    }

    /**
     * Extrai o entityId do PacketPlayInUseEntity.
     * No 1.8 (v1_8_R3) o campo "a" (primeiro declarado) e sempre o entityId —
     * usamos getDeclaredFields() que preserva ordem de declaracao do bytecode.
     */
    private static int extractEntityId(PacketPlayInUseEntity packet) {
        try {
            Field[] fields = packet.getClass().getDeclaredFields();
            for (Field f : fields) {
                if (f.getType() == int.class) {
                    f.setAccessible(true);
                    return f.getInt(packet); // primeiro int = entityId
                }
            }
        } catch (Exception ignored) {}
        return -1;
    }
}
