package com.fastbuilder.replay.core;

import com.fastbuilder.replay.npc.FastBuilderNPC;
import com.fastbuilder.replay.npc.NPCClickListener;
import com.fastbuilder.replay.npc.ReplayNPC;
import com.fastbuilder.replay.utils.NMS;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * Reproduz um Replay tick a tick para um conjunto de listeners (jogadores assistindo).
 * Cria/atualiza NPCs conforme os Recordables gravados, permite play/pause/step.
 */
public class ReplayPlayback {

    public enum State { STOPPED, PLAYING, PAUSED }

    private final Plugin plugin;
    private final Replay replay;
    private final Location origin;

    private final Set<Player> listeners = new HashSet<>();
    private final Map<Integer, ReplayNPC> npcs = new HashMap<>();
    /** entityId do cliente (NPC fake) -> NPC do replay */
    private final Map<Integer, ReplayNPC> npcsByClientId = new HashMap<>();
    /** jogador assistindo -> NPC em que a camera esta presa */
    private final Map<UUID, ReplayNPC> cameraAttached = new HashMap<>();

    private int currentTick = 0;
    private State state = State.STOPPED;
    private BukkitTask task;

    public ReplayPlayback(Plugin plugin, Replay replay, Location origin) {
        this.plugin = plugin;
        this.replay = replay;
        this.origin = origin.clone();
    }

    public Location getOrigin()           { return origin; }
    public Set<Player> getListeners()     { return listeners; }
    public ReplayNPC getNPC(int entityId) { return npcs.get(entityId); }
    public ReplayNPC getNPCByClientId(int clientEntityId) { return npcsByClientId.get(clientEntityId); }
    public int getCurrentTick()           { return currentTick; }
    public int getTotalTicks()            { return replay.getLength(); }
    public State getState()               { return state; }

    public void addListener(Player player) {
        listeners.add(player);
        for (ReplayNPC npc : npcs.values()) npc.addListener(player);

        // Injeta deteccao de clique no NPC: ao clicar (esquerdo ou direito),
        // anexa a camera do jogador ao NPC (como espectador dentro da entidade).
        NPCClickListener.inject(plugin, player, (clicker, clientEntityId) -> {
            ReplayNPC npc = npcsByClientId.get(clientEntityId);
            if (npc != null) attachCamera(clicker, npc);
        });
    }

    public void removeListener(Player player) {
        listeners.remove(player);
        detachCamera(player);
        for (ReplayNPC npc : npcs.values()) npc.removeListener(player);
        NPCClickListener.uninject(player);
    }

    /** Coloca o jogador "dentro" do NPC via PacketPlayOutCamera (modo espectador). */
    public void attachCamera(Player viewer, ReplayNPC npc) {
        if (viewer == null || npc == null) return;

        cameraAttached.put(viewer.getUniqueId(), npc);
        if (npc instanceof FastBuilderNPC) {
            NMS.setCameraTarget(viewer, ((FastBuilderNPC) npc).getNmsEntity());
        }

        Location npcLoc = npc.getLocation();
        if (npcLoc != null) viewer.teleport(npcLoc);
    }

    /** Restaura a camera do jogador para si mesmo. */
    public void detachCamera(Player viewer) {
        if (viewer == null) return;
        cameraAttached.remove(viewer.getUniqueId());
        if (viewer.isOnline()) NMS.resetCamera(viewer);
    }

    public boolean isCameraAttached(Player viewer) {
        return viewer != null && cameraAttached.containsKey(viewer.getUniqueId());
    }

    private void syncAttachedViewers() {
        for (Map.Entry<UUID, ReplayNPC> entry : cameraAttached.entrySet()) {
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer == null || !viewer.isOnline()) continue;
            Location npcLoc = entry.getValue().getLocation();
            if (npcLoc != null) viewer.teleport(npcLoc);
        }
    }

    /** Cria os NPCs iniciais e prepara tudo para reproducao (chame antes de play()) */
    public void setup() {
        // Spawna NPCs para entidades que ja existiam no replay desde o tick 0
        for (Map.Entry<Integer, EntityInfo> e : replay.getEntityInfo().entrySet()) {
            spawnNpc(e.getKey(), e.getValue());
        }
    }

    public void spawnNpc(int entityId, EntityInfo info) {
        if (npcs.containsKey(entityId)) return;
        FastBuilderNPC npc = new FastBuilderNPC(info.getName(), origin.getWorld());
        npc.setSkin(info.getSkin());
        npc.setLocation(origin);
        for (Player p : listeners) npc.addListener(p);
        npc.spawn();
        npcs.put(entityId, npc);
        npcsByClientId.put(npc.getClientEntityId(), npc);
    }

    public void play() {
        if (state == State.PLAYING) return;
        State old = state;
        state = State.PLAYING;
        fireStateChange(old, state);
        if (task == null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 0L, 1L);
        }
    }

    public void pause() {
        if (state == State.PAUSED) return;
        State old = state;
        state = State.PAUSED;
        fireStateChange(old, state);
    }

    private void tick() {
        if (state != State.PLAYING) return;

        if (currentTick >= replay.getLength()) {
            State old = state;
            state = State.PAUSED;
            fireStateChange(old, state);
            fireEndEvent();
            return;
        }

        applyTick(currentTick, false);
        syncAttachedViewers();
        currentTick++;
    }

    /** Avanca 1 tick manualmente (mesmo se pausado) */
    public void stepForward() {
        if (currentTick >= replay.getLength()) return;
        state = State.PAUSED;
        applyTick(currentTick, false);
        syncAttachedViewers();
        currentTick++;
    }

    /**
     * Volta 1 tick manualmente.
     * currentTick e o cursor apontando para o PROXIMO tick a aplicar — ou seja,
     * o ultimo tick ja aplicado e (currentTick - 1). Para voltar, desfazemos
     * esse ultimo tick aplicado e movemos o cursor para tras.
     */
    public void stepBackward() {
        if (currentTick <= 0) return;
        state = State.PAUSED;
        undoTick(currentTick - 1);
        syncAttachedViewers();
        currentTick--;
    }

    private void applyTick(int tick, boolean reverse) {
        List<Recordable> list = replay.getReplayData().get(tick);
        if (list == null) return;
        for (Recordable r : list) r.play(this);
    }

    private void undoTick(int tick) {
        List<Recordable> list = replay.getReplayData().get(tick);
        if (list == null) return;
        for (Recordable r : list) {
            if (r instanceof UndoRecordable) {
                ((UndoRecordable) r).undo(this);
            } else {
                // Recordables sem undo definido (ex: posicao) simplesmente
                // sao re-aplicados no tick anterior para "voltar" visualmente
            }
        }
        // Reaplica o tick anterior para restaurar posicao/estado visual
        if (tick > 0) applyTick(tick - 1, false);
    }

    /** Encerra o replay: remove todos os NPCs e reverte blocos client-side */
    public void end() {
        state = State.STOPPED;
        if (task != null) { task.cancel(); task = null; }

        // Desfaz todos os blocos aplicados (do tick atual at\u00e9 0)
        for (int i = currentTick - 1; i >= 0; i--) {
            List<Recordable> list = replay.getReplayData().get(i);
            if (list == null) continue;
            for (Recordable r : list) {
                if (r instanceof UndoRecordable) ((UndoRecordable) r).undo(this);
            }
        }

        for (Player p : new ArrayList<>(listeners)) detachCamera(p);
        for (ReplayNPC npc : npcs.values()) npc.remove();
        npcs.clear();
        npcsByClientId.clear();
        cameraAttached.clear();
        for (Player p : listeners) NPCClickListener.uninject(p);
        listeners.clear();
        currentTick = 0;

        fireEndEvent();
    }

    private void fireEndEvent() {
        Bukkit.getPluginManager().callEvent(new PlaybackEndEvent(this));
    }

    public void fireStateChange(State old, State now) {
        Bukkit.getPluginManager().callEvent(new PlaybackStateChangeEvent(this, old, now));
    }
}
