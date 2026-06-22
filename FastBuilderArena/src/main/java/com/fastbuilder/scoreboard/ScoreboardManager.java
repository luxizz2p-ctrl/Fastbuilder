package com.fastbuilder.scoreboard;

import com.fastbuilder.FastBuilderArena;
import com.fastbuilder.arena.PlayerSession;
import com.fastbuilder.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.util.*;

public class ScoreboardManager {

    private final FastBuilderArena plugin;

    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    // PB por jogador por arena (persiste enquanto servidor roda): UUID -> (arenaName -> melhorTempo)
    private final Map<UUID, Map<String, Long>> personalBests = new HashMap<>();
    private final Map<UUID, String> playerNames = new HashMap<>();

    // Cache do ultimo valor exibido por linha, para nao re-enviar pacote se nao mudou
    private final Map<UUID, Map<Integer, String>> lineCache = new HashMap<>();

    public ScoreboardManager(FastBuilderArena plugin) {
        this.plugin = plugin;
    }

    // ---- PB ----

    public void submitTime(Player player, String arenaName, long timeMs) {
        UUID uuid = player.getUniqueId();
        playerNames.put(uuid, player.getName());
        Map<String, Long> arenaMap = personalBests.computeIfAbsent(uuid, k -> new HashMap<>());
        Long cur = arenaMap.get(arenaName);
        if (cur == null || timeMs < cur) {
            arenaMap.put(arenaName, timeMs);
        }
    }

    public long getPb(UUID uuid, String arenaName) {
        Map<String, Long> m = personalBests.get(uuid);
        if (m == null) return -1;
        Long v = m.get(arenaName);
        return v == null ? -1 : v;
    }

    public void resetPb(UUID uuid, String arenaName) {
        Map<String, Long> m = personalBests.get(uuid);
        if (m != null) m.remove(arenaName);
    }

    // ---- Leaderboard de sessao: top3 dos jogadores ATUALMENTE na arena ----

    /**
     * Retorna o top3 dos jogadores que estao agora nessa arena,
     * ordenado pelo melhor PB da sessao atual.
     * Se sair da arena, some do top.
     */
    private List<Map.Entry<String, Long>> getSessionTop3(String arenaName) {
        Map<String, Long> inArena = new LinkedHashMap<>();

        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerSession session = plugin.getSessionManager().get(p.getUniqueId());
            if (session == null) continue;
            if (!session.getArena().getName().equals(arenaName)) continue;

            long pb = getPb(p.getUniqueId(), arenaName);
            if (pb < 0) continue; // ainda nao marcou nenhum ponto nessa sessao

            inArena.put(p.getName(), pb);
        }

        List<Map.Entry<String, Long>> list = new ArrayList<>(inArena.entrySet());
        list.sort(Comparator.comparingLong(Map.Entry::getValue));
        return list;
    }

    private String getLeaderEntry(String arenaName, int index) {
        List<Map.Entry<String, Long>> list = getSessionTop3(arenaName);
        if (index >= list.size()) return "---";
        Map.Entry<String, Long> e = list.get(index);
        String template = plugin.getConfig().getString("scoreboard.leaderboard", "&b&l<p>: &f<t>");
        return Utils.color(template
                .replace("<p>", e.getKey())
                .replace("<t>", PlayerSession.formatTime(e.getValue()) + "s"));
    }

    // ---- Scoreboard ----

    private static String uniqueEntry(int score) {
        ChatColor[] colors = ChatColor.values();
        int a = (score - 1) / colors.length;
        int b = (score - 1) % colors.length;
        return colors[a % colors.length].toString() + colors[b].toString();
    }

    public void createScoreboard(Player player) {
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true)) return;

        removeScoreboardInternal(player);

        org.bukkit.scoreboard.ScoreboardManager bm = Bukkit.getScoreboardManager();
        Scoreboard board = bm.getNewScoreboard();
        boards.put(player.getUniqueId(), board);
        lineCache.put(player.getUniqueId(), new HashMap<>());

        Objective obj = board.registerNewObjective("fb_sb", "dummy");
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.setDisplayName(Utils.color(
                plugin.getConfig().getString("scoreboard.title", "&b&lFASTBUILDER")));

        org.bukkit.configuration.ConfigurationSection scores =
                plugin.getConfig().getConfigurationSection("scoreboard.scores");
        if (scores != null) {
            for (String key : scores.getKeys(false)) {
                int s;
                try { s = Integer.parseInt(key); } catch (NumberFormatException ex) { continue; }

                String entry = uniqueEntry(s);
                Team team = board.registerNewTeam("fb_" + s);
                team.addEntry(entry);
                team.setPrefix("");
                team.setSuffix("");
                obj.getScore(entry).setScore(s);
            }
        }

        player.setScoreboard(board);
    }

    public void updateScoreboard(Player player, long currentTicks, int blocksPlaced, String arenaName) {
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true)) return;

        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null) return;
        Map<Integer, String> cache = lineCache.get(player.getUniqueId());
        if (cache == null) return;

        long pbTicks = getPb(player.getUniqueId(), arenaName);
        String pbStr    = pbTicks >= 0 ? PlayerSession.formatTime(pbTicks) + "s" : "---";
        String timeStr  = currentTicks >= 0 ? PlayerSession.formatTime(currentTicks) + "s" : "---";
        String blockStr = String.valueOf(blocksPlaced);
        String leader1  = getLeaderEntry(arenaName, 0);
        String leader2  = getLeaderEntry(arenaName, 1);
        String leader3  = getLeaderEntry(arenaName, 2);
        // Points from active session
        PlayerSession activeSession = plugin.getSessionManager().get(player.getUniqueId());
        String pointsStr = activeSession != null ? String.valueOf(activeSession.getPoints()) : "0";

        org.bukkit.configuration.ConfigurationSection scores =
                plugin.getConfig().getConfigurationSection("scoreboard.scores");
        if (scores == null) return;

        for (String key : scores.getKeys(false)) {
            int s;
            try { s = Integer.parseInt(key); } catch (NumberFormatException ex) { continue; }

            String raw = scores.getString(key, "");
            raw = raw
                    .replace("%pb%", pbStr)
                    .replace("%time%", timeStr)
                    .replace("%blocks%", blockStr)
                    .replace("%leader_1%", leader1)
                    .replace("%leader_2%", leader2)
                    .replace("%leader_3%", leader3)
                    .replace("%points%", pointsStr);

            // Remove o discriminador inicial (&X) — unicidade ja esta na entry do Team
            String visible = raw;
            if (visible.length() >= 2 && visible.charAt(0) == '&') {
                visible = visible.substring(2);
            }
            visible = Utils.color(visible);

            // So atualiza se mudou
            String cached = cache.get(s);
            if (visible.equals(cached)) continue;
            cache.put(s, visible);

            Team team = board.getTeam("fb_" + s);
            if (team == null) continue;

            // LIMITE REAL DO PROTOCOLO 1.8: 16 bytes no prefix + 16 no suffix = 32 total,
            // contando os codigos de cor (&X = 2 bytes cada). Cortamos sem quebrar um
            // codigo de cor ao meio, e propagamos a ultima cor ativa para o suffix.
            if (visible.length() <= 16) {
                team.setPrefix(visible);
                team.setSuffix("");
            } else {
                String pre = safeCut(visible, 16);
                String rest = visible.substring(pre.length());
                String lastColor = ChatColor.getLastColors(pre);
                // So adiciona a cor de continuidade se ainda sobrar espaco depois dela
                String suf = (lastColor.length() < 16) ? safeCut(lastColor + rest, 16) : safeCut(rest, 16);
                team.setPrefix(pre);
                team.setSuffix(suf);
            }
        }
    }

    /**
     * Corta a string em ate maxLen chars sem quebrar codigos de cor (§X).
     * Tambem nao corta no meio de um par §X.
     */
    private String safeCut(String s, int maxLen) {
        if (s.length() <= maxLen) return s;
        // Caminha char a char ate maxLen, recuando se terminar em §
        int end = maxLen;
        if (end > 0 && s.charAt(end - 1) == ChatColor.COLOR_CHAR) end--;
        return s.substring(0, end);
    }

    public void removeScoreboard(Player player) {
        removeScoreboardInternal(player);
        org.bukkit.scoreboard.ScoreboardManager bm = Bukkit.getScoreboardManager();
        if (bm != null) player.setScoreboard(bm.getMainScoreboard());
    }

    private void removeScoreboardInternal(Player player) {
        boards.remove(player.getUniqueId());
        lineCache.remove(player.getUniqueId());
    }

    public void startUpdateTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    PlayerSession session = plugin.getSessionManager().get(p.getUniqueId());
                    if (session == null) continue;
                    if (!boards.containsKey(p.getUniqueId())) continue;

                    // Ticks decorridos (rodando) ou ultimo tempo congelado (parado)
                    long ticks = session.getElapsedTicks();

                    updateScoreboard(p, ticks, session.getPlacedBlocks().size(), session.getArena().getName());
                }
            }
        }, 0L, 1L); // a cada tick (0ms de delay) — o cache de linha evita flood de pacotes
    }
}
