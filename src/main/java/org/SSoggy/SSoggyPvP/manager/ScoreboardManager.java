package org.SSoggy.SSoggyPvP.manager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Scoreboard;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

public class ScoreboardManager {

    private static final String OBJECTIVE_NAME = "ssoggy";

    private final PvPTogglePlugin plugin;
    private BukkitTask task;
    private String title;

    public ScoreboardManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfigValues();
    }

    public void loadConfigValues() {
        this.title = ConfigUtil.getMessage(plugin.getConfig(), "scoreboard.title", "&6&l⚔ SSoggyPvP");
    }

    public void start() {
        task = new BukkitRunnable() {
            @Override
            public void run() {
                updateAll();
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        org.bukkit.scoreboard.ScoreboardManager sm = Bukkit.getScoreboardManager();
        if (sm == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(sm.getMainScoreboard());
        }
    }

    public void updateAll() {
        org.bukkit.scoreboard.ScoreboardManager sm = Bukkit.getScoreboardManager();
        if (sm == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayer(sm, player);
        }
    }

    /** Refreshes a single player's sidebar immediately (e.g. after toggling it). */
    public void updatePlayer(Player player) {
        org.bukkit.scoreboard.ScoreboardManager sm = Bukkit.getScoreboardManager();
        if (sm != null) updatePlayer(sm, player);
    }

    private void updatePlayer(org.bukkit.scoreboard.ScoreboardManager sm, Player player) {
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());

        if (!data.isScoreboardEnabled()) {
            if (player.getScoreboard() != sm.getMainScoreboard()) {
                player.setScoreboard(sm.getMainScoreboard());
            }
            return;
        }

        Scoreboard board = player.getScoreboard();
        if (board == null || board == sm.getMainScoreboard()) {
            board = sm.getNewScoreboard();
            player.setScoreboard(board);
        }

        Objective objective = board.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            objective = board.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY,
                    MessageUtil.colorize(title), RenderType.INTEGER);
        }
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        // clear previous lines, then write fresh ones top-down
        for (String entry : new HashSet<>(board.getEntries())) {
            board.resetScores(entry);
        }

        boolean effective = plugin.getPvPManager().isEffectivePvPEnabled(player);
        boolean forced = plugin.getPvPManager().isForcedPvP(player);
        boolean inZone = plugin.getZoneManager().getZoneAt(player.getLocation()) != null;
        long debt = data.getPvpDebtSeconds();
        long cycle = plugin.getPlaytimeManager().getCycleSeconds();
        // next unprocessed milestone, so a changed cycle length stays correct
        long nextCycle = (!forced && cycle > 0 && !player.hasPermission("pvptoggle.bypass"))
                ? Math.max(0, (data.getProcessedCycles() + 1L) * cycle - data.getTotalPlaytimeSeconds()) : 0;
        long combat = plugin.getPvPManager().getCombatRemainingSeconds(player);

        List<String> lines = buildLines(effective, forced, inZone ? "Zone" : "Debt",
                debt, nextCycle, data.getTotalPlaytimeSeconds(), combat);
        int score = lines.size();
        for (String line : lines) {
            objective.getScore(line).setScore(score--);
        }
    }

    /** Pure line builder so it can be unit-tested without a server. */
    static List<String> buildLines(boolean effective, boolean forced, String forcedReason,
                                   long debtSeconds, long nextCycleSeconds, long playtimeSeconds,
                                   long combatSeconds) {
        List<String> lines = new ArrayList<>();
        lines.add("&7PvP: " + (effective ? "&a&lON" : "&c&lOFF"));
        if (forced) {
            lines.add("&7Forced: &c&l" + forcedReason);
        }
        if (debtSeconds > 0) {
            lines.add("&7Debt: &f" + MessageUtil.formatTime(debtSeconds));
        }
        if (!forced && nextCycleSeconds > 0) {
            lines.add("&7Next forced: &f" + MessageUtil.formatTime(nextCycleSeconds));
        }
        if (combatSeconds > 0) {
            lines.add("&7Combat: &c" + MessageUtil.formatTime(combatSeconds));
        }
        lines.add("&7Playtime: &f" + MessageUtil.formatTime(playtimeSeconds));
        return lines.stream().map(MessageUtil::colorize).toList();
    }
}
