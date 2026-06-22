package com.fastbuilder.arena;

import com.fastbuilder.utils.TickUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerSession {

    private final UUID uuid;
    private final ArenaData arena;
    private final int islandIndex;

    /**
     * Tick do servidor (MinecraftServer.currentTick) em que o timer comecou.
     * -1 = nunca iniciado.
     */
    private int startTick = -1;
    private boolean running = false;

    /**
     * Tempo "congelado" em ticks — salvo quando o timer para (ponto ou queda).
     * Fica visivel na scoreboard mesmo depois de parar. -1 = nenhum tempo ainda.
     */
    private long frozenTicks = -1;

    private final List<Location> placedBlocks = new ArrayList<>();
    private int points = 0;
    private boolean resetting = false;

    private Material selectedBlock = Material.SANDSTONE;
    private byte selectedData = 0;

    public PlayerSession(UUID uuid, ArenaData arena, int islandIndex) {
        this.uuid = uuid;
        this.arena = arena;
        this.islandIndex = islandIndex;
    }

    /** Inicia o timer marcando o tick atual do servidor. */
    public void startTimer() {
        if (!running) {
            startTick = TickUtils.getCurrentTick();
            running = true;
        }
    }

    /**
     * Para o timer e "congela" o tempo em ticks.
     * Retorna o tempo em ticks (multiplicar por 0.05 para segundos).
     */
    public long stopTimer() {
        if (!running) return frozenTicks >= 0 ? frozenTicks : 0;
        running = false;
        long elapsedTicks = TickUtils.getCurrentTick() - startTick;
        startTick = -1;
        frozenTicks = elapsedTicks;
        return elapsedTicks;
    }

    /**
     * Formata ticks para segundos no formato do original: ticks * 0.05
     * Ex: 42 ticks -> "2.100", 77 ticks -> "3.850"
     */
    public static String formatTime(long ticks) {
        return String.format("%.3f", ticks * 0.05);
    }

    /**
     * Formata diff entre dois tempos em ticks com sinal.
     * Ex: diff=-4 ticks -> "-0.200", diff=1 tick -> "+0.050"
     */
    public static String formatDiff(long elapsedTicks, long pbTicks) {
        long diff = elapsedTicks - pbTicks;
        if (diff == 0) return "+0.000";
        String sign = diff > 0 ? "+" : "-";
        return sign + String.format("%.3f", Math.abs(diff) * 0.05);
    }

    public void addBlock(Location l)          { placedBlocks.add(l.clone()); }
    public List<Location> getPlacedBlocks()   { return placedBlocks; }
    public void clearBlocks()                 { placedBlocks.clear(); }

    public boolean isRunning()                { return running; }
    public UUID getUuid()                     { return uuid; }
    public ArenaData getArena()               { return arena; }
    public int getIslandIndex()               { return islandIndex; }
    public int getPoints()                    { return points; }
    public void addPoint()                    { points++; }

    /** Tempo congelado em ticks (ultimo tempo registrado). -1 se nenhum ainda. */
    public long getFrozenTicks()              { return frozenTicks; }

    /**
     * Ticks decorridos desde o inicio do timer, ou tempo congelado se parado.
     * -1 se o timer nunca foi iniciado nessa run.
     */
    public long getElapsedTicks() {
        if (running) return TickUtils.getCurrentTick() - startTick;
        return frozenTicks; // -1 se nunca iniciou
    }

    public boolean isResetting()              { return resetting; }
    public void setResetting(boolean v)       { this.resetting = v; }
    public Material getSelectedBlock()        { return selectedBlock; }
    public byte getSelectedData()             { return selectedData; }
    public void setSelectedBlock(Material m, byte d) { selectedBlock = m; selectedData = d; }

    public Location getSpawn() { return arena.getSpawn(islandIndex); }
}
