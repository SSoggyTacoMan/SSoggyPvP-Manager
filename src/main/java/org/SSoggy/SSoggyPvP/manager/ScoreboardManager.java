package org.SSoggy.SSoggyPvP.manager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.StatusLines;

/** Shows the status sidebar, stepping aside when another plugin gives the player its own scoreboard. */
public class ScoreboardManager {

    private static final String OBJECTIVE_NAME = "ssoggypvp";

    private final PvPTogglePlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private BukkitTask task;
    private boolean enabled;
    private String title;

    public ScoreboardManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfigValues();
    }

    public void loadConfigValues() {
        this.enabled = plugin.getConfig().getBoolean("scoreboard.enabled");
        this.title = MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(), "scoreboard.title"));
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin,
                () -> Bukkit.getOnlinePlayers().forEach(this::updatePlayer), 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        Bukkit.getOnlinePlayers().forEach(this::hide);
        boards.clear();
    }

    public void handleQuit(UUID playerId) {
        boards.remove(playerId);
    }

    /** Shows, refreshes or hides the player's sidebar to match the config and their own setting. */
    public void updatePlayer(Player player) {
        if (!enabled || !plugin.getPvPManager().getPlayerData(player.getUniqueId()).isScoreboardEnabled()) {
            hide(player);
            return;
        }
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null || !board.equals(player.getScoreboard())) {
            if (!player.getScoreboard().equals(Bukkit.getScoreboardManager().getMainScoreboard())) {
                boards.remove(player.getUniqueId());
                return;
            }
            board = createBoard();
            boards.put(player.getUniqueId(), board);
            player.setScoreboard(board);
        }
        render(board, StatusLines.build(plugin, player));
    }

    private void hide(Player player) {
        Scoreboard board = boards.remove(player.getUniqueId());
        if (board != null && board.equals(player.getScoreboard())) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    private Scoreboard createBoard() {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        board.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY, title).setDisplaySlot(DisplaySlot.SIDEBAR);
        return board;
    }

    /** Touches only what changed, so the sidebar does not flicker. */
    private void render(Scoreboard board, List<String> lines) {
        Objective objective = board.getObjective(OBJECTIVE_NAME);
        if (!title.equals(objective.getDisplayName())) objective.setDisplayName(title);

        Set<String> shown = new HashSet<>(lines);
        for (String entry : board.getEntries()) {
            if (!shown.contains(entry)) board.resetScores(entry);
        }
        int score = lines.size();
        for (String line : lines) {
            objective.getScore(line).setScore(score--);
        }
    }
}
