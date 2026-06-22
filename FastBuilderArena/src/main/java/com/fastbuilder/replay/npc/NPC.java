package com.fastbuilder.replay.npc;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.server.v1_8_R3.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * NPC fake usando EntityPlayer real do NMS.
 * Portado da speedcubingLib (top.speedcubing.lib.bukkit.entity.NPC) para eliminar
 * a dependencia externa, mantendo a mesma logica comprovada de pacotes.
 */
@SuppressWarnings("deprecation")
public class NPC {

    private final Set<PlayerConnection> tracker = new HashSet<>();
    public final EntityPlayer entityPlayer;

    private ItemStack itemInHand;
    private final ItemStack[] armor = new ItemStack[4];
    private boolean nameTagHidden;

    public NPC(String name, UUID uuid) {
        WorldServer world = ((CraftWorld) Bukkit.getWorlds().get(0)).getHandle();
        entityPlayer = new EntityPlayer(
                ((CraftServer) Bukkit.getServer()).getServer(),
                world,
                new GameProfile(uuid == null ? UUID.randomUUID() : uuid, name),
                new PlayerInteractManager(world)
        );
        // Habilita a camada externa da skin (jaqueta, manga, etc)
        entityPlayer.getDataWatcher().watch(10, (byte) 127);
        // Desativa colisao server-side (nao impede push client-side no 1.8, mas evita
        // que o servidor empurre o jogador de volta caso processe colisao)
        entityPlayer.noclip = true;
    }

    public NPC addListener(Player player) {
        tracker.add(((CraftPlayer) player).getHandle().playerConnection);
        return this;
    }

    public NPC removeListener(Player player) {
        tracker.remove(((CraftPlayer) player).getHandle().playerConnection);
        return this;
    }

    public NPC setLocation(double x, double y, double z, float yaw, float pitch) {
        entityPlayer.setLocation(x, y, z, yaw, pitch);
        return this;
    }

    public NPC setLocation(Location location) {
        return setLocation(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }

    public Location getLocation(org.bukkit.World world) {
        return new Location(world, entityPlayer.locX, entityPlayer.locY, entityPlayer.locZ, entityPlayer.yaw, entityPlayer.pitch);
    }

    /** Spawna o NPC para todos os listeners atuais */
    public NPC spawn() {
        PacketPlayOutPlayerInfo addInfo = new PacketPlayOutPlayerInfo(PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER, entityPlayer);
        PacketPlayOutNamedEntitySpawn spawnPkt = new PacketPlayOutNamedEntitySpawn(entityPlayer);
        PacketPlayOutEntityHeadRotation headPkt = new PacketPlayOutEntityHeadRotation(entityPlayer, (byte) ((int) (entityPlayer.yaw * 256 / 360)));

        for (PlayerConnection conn : tracker) {
            conn.sendPacket(addInfo);
            conn.sendPacket(spawnPkt);
            conn.sendPacket(headPkt);
        }

        if (nameTagHidden) hideNametag();
        if (itemInHand != null) setItemInHand(itemInHand);
        for (int i = 0; i < 4; i++) if (armor[i] != null) setArmor(i + 1, armor[i]);

        return this;
    }

    /** Remove o NPC da tab list (mantendo-o visivel no mundo) */
    public NPC hideFromTab() {
        PacketPlayOutPlayerInfo removePkt = new PacketPlayOutPlayerInfo(PacketPlayOutPlayerInfo.EnumPlayerInfoAction.REMOVE_PLAYER, entityPlayer);
        for (PlayerConnection conn : tracker) conn.sendPacket(removePkt);
        return this;
    }

    public NPC despawn() {
        PacketPlayOutEntityDestroy packet = new PacketPlayOutEntityDestroy(entityPlayer.getId());
        for (PlayerConnection conn : tracker) conn.sendPacket(packet);
        return this;
    }

    public NPC setSneaking(boolean sneaking) {
        entityPlayer.setSneaking(sneaking);
        PacketPlayOutEntityMetadata metadata = new PacketPlayOutEntityMetadata(entityPlayer.getId(), entityPlayer.getDataWatcher(), true);
        for (PlayerConnection conn : tracker) conn.sendPacket(metadata);
        return this;
    }

    public NPC setItemInHand(ItemStack item) {
        this.itemInHand = (item == null || item.getType() == Material.AIR) ? null : item;
        PacketPlayOutEntityEquipment packet = new PacketPlayOutEntityEquipment(entityPlayer.getId(), 0, CraftItemStack.asNMSCopy(itemInHand));
        for (PlayerConnection conn : tracker) conn.sendPacket(packet);
        return this;
    }

    /** slot: 1=boots, 2=leggings, 3=chestplate, 4=helmet */
    public NPC setArmor(int slot, ItemStack item) {
        this.armor[slot - 1] = item;
        PacketPlayOutEntityEquipment packet = new PacketPlayOutEntityEquipment(entityPlayer.getId(), slot, CraftItemStack.asNMSCopy(item));
        for (PlayerConnection conn : tracker) conn.sendPacket(packet);
        return this;
    }

    public NPC hideNametag() {
        this.nameTagHidden = true;
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), "fb_replay_npc_" + entityPlayer.getId());
        team.setNameTagVisibility(ScoreboardTeamBase.EnumNameTagVisibility.NEVER);
        team.getPlayerNameSet().add(entityPlayer.getName());

        PacketPlayOutScoreboardTeam createPkt = new PacketPlayOutScoreboardTeam(team, 0);
        PacketPlayOutScoreboardTeam addPlayerPkt = new PacketPlayOutScoreboardTeam(team, 3);

        for (PlayerConnection conn : tracker) {
            conn.sendPacket(createPkt);
            conn.sendPacket(addPlayerPkt);
        }
        return this;
    }

    /**
     * Atualiza posicao + rotacao usando EntityTeleport (absoluto, sem interpolacao).
     * Enviado a cada tick do replay — o cliente plota a posicao exata sem lag.
     */
    public NPC updateLocation() {
        int id = entityPlayer.getId();
        byte yawByte   = (byte) ((int) (entityPlayer.yaw   * 256F / 360F));
        byte pitchByte = (byte) ((int) (entityPlayer.pitch * 256F / 360F));

        PacketPlayOutEntityTeleport tpPkt = new PacketPlayOutEntityTeleport(
                id,
                MathHelper.floor(entityPlayer.locX * 32.0D),
                MathHelper.floor(entityPlayer.locY * 32.0D),
                MathHelper.floor(entityPlayer.locZ * 32.0D),
                yawByte, pitchByte, true
        );
        PacketPlayOutEntityHeadRotation headPkt =
                new PacketPlayOutEntityHeadRotation(entityPlayer, yawByte);

        for (PlayerConnection conn : tracker) {
            // Dois teleports consecutivos: o 2o cancela a interpolacao do 1o no cliente 1.8
            conn.sendPacket(tpPkt);
            conn.sendPacket(tpPkt);
            conn.sendPacket(headPkt);
        }
        return this;
    }

    public NPC setSkin(ReplaySkin skin) {
        if (skin == null) return this;
        PropertyMap props = entityPlayer.getProfile().getProperties();
        props.removeAll("textures");
        props.put("textures", new Property("textures", skin.getValue(), skin.getSignature()));
        return this;
    }

    public int getEntityId() { return entityPlayer.getId(); }
    public EntityPlayer getEntityPlayer() { return entityPlayer; }
}
