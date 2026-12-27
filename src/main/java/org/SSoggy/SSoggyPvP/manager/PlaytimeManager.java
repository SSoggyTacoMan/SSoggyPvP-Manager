package org.SSoggy.SSoggyPvP.manager;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.PlayerBossBars;
import org.SSoggy.SSoggyPvP.util.SoundUtil;
import org.SSoggy.SSoggyPvP.util.TitleUtil;

/** Counts playtime, turns finished cycles into forced-PvP debt and counts that debt down. */
public class PlaytimeManager {

    private static final String BYPASS_PERMISSION = "pvptoggle.bypass";

    private final PvPTogglePlugin plugin;
    private final PlayerBossBars debtBars = new PlayerBossBars();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private BukkitTask tickTask;
    private BukkitTask saveTask;

    private boolean enabled;
    private Set<String> disabledWorlds;
    private long cycleSeconds;
    private long debtPerCycle;
    private long maxDebtSeconds; // 0 = unlimited
    private long graceSeconds;
    private long minPlayers;
    private boolean soloAccumulate;
    private boolean soloForced;
    private boolean accumulateWhileForced;
    private long afkSeconds; // 0 = off
    private long killReduction;
    private long deathReduction;
    private boolean announceDebt;
    private boolean actionbarCountdown;
    private long chatReminderInterval; // 0 = off
    private boolean bossbarEnabled;
    private BarColor bossbarColor;
    private BarStyle bossbarStyle;

    /** Per-player state that only matters while the player is online. */
    private static final class Session {
        private float yaw;
        private float pitch;
        private long idleSeconds;
        private long secondsSinceReminder;
        private long peakDebt; // what a full boss bar stands for
    }

    public PlaytimeManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfigValues();
    }

    public void loadConfigValues() {
        FileConfiguration config = plugin.getConfig();
        Logger logger = plugin.getLogger();

        enabled = config.getBoolean("playtime.enabled");
        disabledWorlds = config.getStringList("playtime.disabled-worlds").stream()
                .map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());

        // configs from 2.2.x and older only have hours-per-cycle and forced-minutes
        cycleSeconds = usesLegacyKey(config, "playtime.minutes-per-cycle", "playtime.hours-per-cycle")
                ? ConfigUtil.getAtLeast(config, "playtime.hours-per-cycle", 1, 1, logger) * 3600
                : ConfigUtil.getAtLeast(config, "playtime.minutes-per-cycle", 1, 60, logger) * 60;
        long ratio = config.getLong("playtime.debt-ratio-seconds-per-minute");
        if (ratio >= 0) {
            debtPerCycle = cycleSeconds / 60 * ratio;
        } else if (usesLegacyKey(config, "playtime.forced-seconds", "playtime.forced-minutes")) {
            debtPerCycle = ConfigUtil.getAtLeast(config, "playtime.forced-minutes", 0, 20, logger) * 60;
        } else {
            debtPerCycle = ConfigUtil.getAtLeast(config, "playtime.forced-seconds", 0, 1200, logger);
        }
        maxDebtSeconds = ConfigUtil.getAtLeast(config, "playtime.max-debt-seconds", 0, 0, logger);
        graceSeconds = ConfigUtil.getAtLeast(config, "playtime.new-player-grace-minutes", 0, 0, logger) * 60;

        minPlayers = ConfigUtil.getAtLeast(config, "playtime.min-players", 1, 2, logger);
        soloAccumulate = config.getBoolean("playtime.solo-accumulate");
        soloForced = config.getBoolean("playtime.solo-forced");
        accumulateWhileForced = config.getBoolean("playtime.accumulate-while-forced");
        afkSeconds = ConfigUtil.getAtLeast(config, "playtime.afk-minutes", 0, 0, logger) * 60;
        killReduction = ConfigUtil.getAtLeast(config, "playtime.kill-reduces-debt-seconds", 0, 0, logger);
        deathReduction = ConfigUtil.getAtLeast(config, "playtime.death-reduces-debt-seconds", 0, 0, logger);

        announceDebt = config.getBoolean("playtime.announce-debt");
        actionbarCountdown = config.getBoolean("playtime.actionbar-countdown");
        chatReminderInterval = ConfigUtil.getAtLeast(config, "playtime.chat-reminder-interval", 0, 0, logger);
        bossbarEnabled = config.getBoolean("playtime.bossbar.enabled");
        bossbarColor = ConfigUtil.getEnum(config, "playtime.bossbar.color", BarColor.class, BarColor.RED, logger);
        bossbarStyle = ConfigUtil.getEnum(config, "playtime.bossbar.style", BarStyle.class, BarStyle.SOLID, logger);
    }

    /** True when the server's own config.yml sets only the old key. */
    private static boolean usesLegacyKey(FileConfiguration config, String key, String legacyKey) {
        return !config.contains(key, true) && config.contains(legacyKey, true);
    }

    public void start() {
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        long saveTicks = ConfigUtil.getAtLeast(plugin.getConfig(), "save-interval", 1, 5, plugin.getLogger()) * 60 * 20;
        saveTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            plugin.getPvPManager().saveData();
            plugin.getZoneManager().saveZones();
        }, saveTicks, saveTicks);
    }

    public void stop() {
        if (tickTask != null) tickTask.cancel();
        if (saveTask != null) saveTask.cancel();
        tickTask = null;
        saveTask = null;
        debtBars.clear();
    }

    public void handleQuit(UUID playerId) {
        debtBars.hide(playerId);
        sessions.remove(playerId);
    }

    /** False for players with the bypass permission, in disabled worlds, or when the system is off. */
    public boolean appliesTo(Player player) {
        return countsIn(player) && !player.hasPermission(BYPASS_PERMISSION);
    }

    private boolean countsIn(Player player) {
        return enabled && !disabledWorlds.contains(player.getWorld().getName().toLowerCase(Locale.ROOT));
    }

    void tick() {
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        boolean alone = online.size() < minPlayers;
        for (Player player : online) {
            tick(player, alone);
        }
        plugin.getPvPManager().removeExpiredCombatTags();
    }

    private void tick(Player player, boolean alone) {
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        Session session = sessions.computeIfAbsent(player.getUniqueId(), id -> new Session());
        boolean afk = updateAfk(player, session);

        if (countsIn(player) && !afk && (soloAccumulate || !alone)
                && (accumulateWhileForced || !isIndebted(player, data))) {
            addPlaytime(player, data);
        }
        if (isIndebted(player, data)) {
            countDown(player, data, session, afk || (alone && !soloForced));
        } else {
            clearDebtDisplay(player);
        }
    }

    private void clearDebtDisplay(Player player) {
        debtBars.hide(player.getUniqueId());
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;
        session.peakDebt = 0;
        session.secondsSinceReminder = 0;
    }

    private boolean isIndebted(Player player, PlayerData data) {
        return data.getPvpDebtSeconds() > 0 && appliesTo(player);
    }

    /** A player counts as AFK once the camera has not turned for the configured time. */
    private boolean updateAfk(Player player, Session session) {
        if (afkSeconds == 0) return false;
        Location location = player.getLocation();
        if (location.getYaw() == session.yaw && location.getPitch() == session.pitch) {
            session.idleSeconds++;
        } else {
            session.yaw = location.getYaw();
            session.pitch = location.getPitch();
            session.idleSeconds = 0;
        }
        return session.idleSeconds >= afkSeconds;
    }

    private void addPlaytime(Player player, PlayerData data) {
        long progress = cycleProgress(data) + 1;
        data.setTotalPlaytimeSeconds(data.getTotalPlaytimeSeconds() + 1);
        if (progress < cycleSeconds) {
            data.setCycleProgressSeconds(progress);
            return;
        }
        data.setCycleProgressSeconds(0);
        data.setProcessedCycles(data.getProcessedCycles() + 1);
        if (data.getTotalPlaytimeSeconds() >= graceSeconds && appliesTo(player)) addCycleDebt(player, data);
    }

    /** Data written before 2.3.0 has no stored progress; back then a cycle ended at every multiple. */
    private long cycleProgress(PlayerData data) {
        long progress = data.getCycleProgressSeconds();
        return progress == PlayerData.PROGRESS_UNKNOWN ? data.getTotalPlaytimeSeconds() % cycleSeconds : progress;
    }

    private void addCycleDebt(Player player, PlayerData data) {
        long oldDebt = data.getPvpDebtSeconds();
        long newDebt = oldDebt + debtPerCycle;
        // the cap limits what cycles add; it never shrinks debt an admin set by hand
        if (maxDebtSeconds > 0) newDebt = Math.max(oldDebt, Math.min(newDebt, maxDebtSeconds));
        if (newDebt == oldDebt) return;
        data.setPvpDebtSeconds(newDebt);

        if (!announceDebt) return;
        String time = MessageUtil.formatTime(newDebt);
        MessageUtil.send(player, message(oldDebt > 0 ? "messages.debt-extended" : "messages.debt-started", time));
        SoundUtil.playConfigured(player, plugin.getConfig(), "debt-start");
        TitleUtil.send(player, plugin.getConfig(), "debt-start", "%time%", time);
    }

    private void countDown(Player player, PlayerData data, Session session, boolean paused) {
        if (!paused) {
            data.setPvpDebtSeconds(data.getPvpDebtSeconds() - 1);
            if (data.getPvpDebtSeconds() == 0) {
                endDebt(player);
                return;
            }
        }
        long debt = data.getPvpDebtSeconds();
        String time = MessageUtil.formatTime(debt);
        if (actionbarCountdown) {
            MessageUtil.sendActionBar(player,
                    message(paused ? "messages.debt-actionbar-paused" : "messages.debt-actionbar", time));
        }
        if (chatReminderInterval > 0 && ++session.secondsSinceReminder >= chatReminderInterval) {
            session.secondsSinceReminder = 0;
            MessageUtil.send(player, message("messages.debt-reminder", time));
        }
        if (bossbarEnabled) {
            session.peakDebt = Math.max(session.peakDebt, Math.max(debt, debtPerCycle));
            debtBars.show(player, MessageUtil.colorize(message("playtime.bossbar.title", time)),
                    bossbarColor, bossbarStyle, (double) debt / session.peakDebt);
        } else {
            debtBars.hide(player.getUniqueId());
        }
    }

    private void endDebt(Player player) {
        clearDebtDisplay(player);
        MessageUtil.send(player, message("messages.debt-ended", ""));
        MessageUtil.sendActionBar(player, message("messages.debt-ended-actionbar", ""));
        SoundUtil.playConfigured(player, plugin.getConfig(), "debt-end");
        TitleUtil.send(player, plugin.getConfig(), "debt-end");
    }

    /** Applies the configured debt reductions after one player killed another. */
    public void handlePvPKill(Player killer, Player victim) {
        reduceDebt(killer, killReduction);
        reduceDebt(victim, deathReduction);
    }

    private void reduceDebt(Player player, long seconds) {
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        if (seconds == 0 || !isIndebted(player, data)) return;
        data.setPvpDebtSeconds(data.getPvpDebtSeconds() - seconds);
        if (data.getPvpDebtSeconds() == 0) {
            endDebt(player);
        } else {
            MessageUtil.send(player, message("messages.debt-reduced", MessageUtil.formatTime(data.getPvpDebtSeconds())));
        }
    }

    /** Playtime left until the next cycle that adds debt, or -1 when none ever will. */
    public long getSecondsUntilForcedPvP(Player player) {
        if (debtPerCycle == 0 || !appliesTo(player)) return -1;
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        long remaining = Math.max(1, cycleSeconds - cycleProgress(data));
        long graceLeft = graceSeconds - data.getTotalPlaytimeSeconds() - remaining;
        if (graceLeft > 0) remaining += (graceLeft + cycleSeconds - 1) / cycleSeconds * cycleSeconds;
        return remaining;
    }

    private String message(String key, String time) {
        return ConfigUtil.getMessage(plugin.getConfig(), key, "%time%", time);
    }
}
