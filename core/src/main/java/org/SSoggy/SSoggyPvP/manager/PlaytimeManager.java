package org.SSoggy.SSoggyPvP.manager;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** Counts playtime, turns finished cycles into forced-PvP debt and counts that debt down. */
public final class PlaytimeManager {

    private static final long MAX_MINUTES = 5_256_000L; // 10 years
    private static final long MAX_SECONDS = MAX_MINUTES * 60;

    private final PvPCore core;
    private final Map<UUID, Session> sessions = new HashMap<>();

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

    public PlaytimeManager(PvPCore core) {
        this.core = core;
        loadConfig();
    }

    public void loadConfig() {
        Config config = core.config();

        enabled = config.getBoolean("playtime.enabled");
        disabledWorlds = config.getStringList("playtime.disabled-worlds").stream()
                .map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());

        // configs from 2.2.x and older only have hours-per-cycle and forced-minutes
        cycleSeconds = usesLegacyKey(config, "playtime.minutes-per-cycle", "playtime.hours-per-cycle")
                ? config.getBetween("playtime.hours-per-cycle", 1, MAX_MINUTES / 60, 1) * 3600
                : config.getBetween("playtime.minutes-per-cycle", 1, MAX_MINUTES, 60) * 60;
        long ratio = config.getLong("playtime.debt-ratio-seconds-per-minute");
        if (ratio >= 0) {
            long minutes = cycleSeconds / 60;
            debtPerCycle = ratio > MAX_SECONDS / minutes ? MAX_SECONDS : minutes * ratio;
        } else if (usesLegacyKey(config, "playtime.forced-seconds", "playtime.forced-minutes")) {
            debtPerCycle = config.getBetween("playtime.forced-minutes", 0, MAX_MINUTES, 20) * 60;
        } else {
            debtPerCycle = config.getBetween("playtime.forced-seconds", 0, MAX_SECONDS, 1200);
        }
        maxDebtSeconds = config.getBetween("playtime.max-debt-seconds", 0, MAX_SECONDS, 0);
        graceSeconds = config.getBetween("playtime.new-player-grace-minutes", 0, MAX_MINUTES, 0) * 60;

        minPlayers = config.getAtLeast("playtime.min-players", 1, 2);
        soloAccumulate = config.getBoolean("playtime.solo-accumulate");
        soloForced = config.getBoolean("playtime.solo-forced");
        accumulateWhileForced = config.getBoolean("playtime.accumulate-while-forced");
        afkSeconds = config.getBetween("playtime.afk-minutes", 0, MAX_MINUTES, 0) * 60;
        killReduction = config.getBetween("playtime.kill-reduces-debt-seconds", 0, MAX_SECONDS, 0);
        deathReduction = config.getBetween("playtime.death-reduces-debt-seconds", 0, MAX_SECONDS, 0);

        announceDebt = config.getBoolean("playtime.announce-debt");
        actionbarCountdown = config.getBoolean("playtime.actionbar-countdown");
        chatReminderInterval = config.getAtLeast("playtime.chat-reminder-interval", 0, 0);
        bossbarEnabled = config.getBoolean("playtime.bossbar.enabled");
        bossbarColor = config.getEnum("playtime.bossbar.color", BarColor.class, BarColor.RED);
        bossbarStyle = config.getEnum("playtime.bossbar.style", BarStyle.class, BarStyle.SOLID);
    }

    /** True when the server's own config.yml sets only the old key. */
    private static boolean usesLegacyKey(Config config, String key, String legacyKey) {
        return !config.isSet(key) && config.isSet(legacyKey);
    }

    public void forget(UUID playerId) {
        sessions.remove(playerId);
    }

    /** False for players with the bypass permission, in disabled worlds, or when the system is off. */
    public boolean appliesTo(PvPPlayer player) {
        return countsIn(player) && !player.hasPermission(PvPCore.BYPASS_PERMISSION);
    }

    private boolean countsIn(PvPPlayer player) {
        return enabled && !disabledWorlds.contains(player.world().toLowerCase(Locale.ROOT));
    }

    /** Call once a second. */
    public void tick() {
        boolean alone = core.platform().onlinePlayers().size() < minPlayers;
        for (PvPPlayer player : core.platform().onlinePlayers()) {
            tick(player, alone);
        }
    }

    private void tick(PvPPlayer player, boolean alone) {
        PlayerData data = core.players().get(player);
        Session session = sessions.computeIfAbsent(player.id(), id -> new Session());
        boolean afk = updateAfk(player, session);

        if (countsIn(player) && !afk && (soloAccumulate || !alone)
                && (accumulateWhileForced || !isIndebted(player, data))) {
            addPlaytime(player, data);
        }
        if (isIndebted(player, data)) {
            // hiding in a safe zone must not make the debt go away
            boolean safe = !core.rules().stateOf(player).on();
            countDown(player, data, session, afk || safe || (alone && !soloForced));
        } else {
            clearDebtDisplay(player);
        }
    }

    private void clearDebtDisplay(PvPPlayer player) {
        player.hideBar(PvPPlayer.Bar.DEBT);
        Session session = sessions.get(player.id());
        if (session == null) return;
        session.peakDebt = 0;
        session.secondsSinceReminder = 0;
    }

    private boolean isIndebted(PvPPlayer player, PlayerData data) {
        return data.getPvpDebtSeconds() > 0 && appliesTo(player);
    }

    /** A player counts as AFK once the camera has not turned for the configured time. */
    private boolean updateAfk(PvPPlayer player, Session session) {
        if (afkSeconds == 0) return false;
        if (player.yaw() == session.yaw && player.pitch() == session.pitch) {
            session.idleSeconds++;
        } else {
            session.yaw = player.yaw();
            session.pitch = player.pitch();
            session.idleSeconds = 0;
        }
        return session.idleSeconds >= afkSeconds;
    }

    private void addPlaytime(PvPPlayer player, PlayerData data) {
        long progress = cycleProgress(data) + 1;
        data.setTotalPlaytimeSeconds(data.getTotalPlaytimeSeconds() + 1);
        if (progress < cycleSeconds) {
            data.setCycleProgressSeconds(progress);
            return;
        }
        data.setCycleProgressSeconds(0);
        int cycles = data.getProcessedCycles();
        data.setProcessedCycles(cycles == Integer.MAX_VALUE ? cycles : cycles + 1);
        if (data.getTotalPlaytimeSeconds() >= graceSeconds && appliesTo(player)) addCycleDebt(player, data);
    }

    /** Data written before 2.3.0 has no stored progress; back then a cycle ended at every multiple. */
    private long cycleProgress(PlayerData data) {
        long progress = data.getCycleProgressSeconds();
        return progress == PlayerData.PROGRESS_UNKNOWN ? data.getTotalPlaytimeSeconds() % cycleSeconds : progress;
    }

    private void addCycleDebt(PvPPlayer player, PlayerData data) {
        long oldDebt = data.getPvpDebtSeconds();
        long newDebt = oldDebt + debtPerCycle;
        // the cap limits what cycles add; it never shrinks debt an admin set by hand
        if (maxDebtSeconds > 0) newDebt = Math.max(oldDebt, Math.min(newDebt, maxDebtSeconds));
        if (newDebt == oldDebt) return;
        data.setPvpDebtSeconds(newDebt);

        if (!announceDebt) return;
        String time = Text.time(newDebt);
        core.message(player, oldDebt > 0 ? "debt-extended" : "debt-started", "%time%", time);
        core.sound(player, "debt-start");
        core.title(player, "debt-start", "%time%", time);
    }

    private void countDown(PvPPlayer player, PlayerData data, Session session, boolean paused) {
        if (!paused) {
            data.setPvpDebtSeconds(data.getPvpDebtSeconds() - 1);
            if (data.getPvpDebtSeconds() == 0) {
                endDebt(player);
                return;
            }
        }
        long debt = data.getPvpDebtSeconds();
        String time = Text.time(debt);
        if (actionbarCountdown) {
            core.actionBar(player, paused ? "debt-actionbar-paused" : "debt-actionbar", "%time%", time);
        }
        if (chatReminderInterval > 0 && ++session.secondsSinceReminder >= chatReminderInterval) {
            session.secondsSinceReminder = 0;
            core.message(player, "debt-reminder", "%time%", time);
        }
        if (bossbarEnabled) {
            session.peakDebt = Math.max(session.peakDebt, Math.max(debt, debtPerCycle));
            player.showBar(PvPPlayer.Bar.DEBT, core.config().text("playtime.bossbar.title", "%time%", time),
                    bossbarColor, bossbarStyle, (float) debt / session.peakDebt);
        } else {
            player.hideBar(PvPPlayer.Bar.DEBT);
        }
    }

    private void endDebt(PvPPlayer player) {
        clearDebtDisplay(player);
        core.message(player, "debt-ended");
        core.actionBar(player, "debt-ended-actionbar");
        core.sound(player, "debt-end");
        core.title(player, "debt-end");
    }

    /** Applies the configured debt reductions after one player killed another. {@code killer} may be null if offline. */
    void onKill(PvPPlayer killer, PvPPlayer victim) {
        if (killer != null) reduceDebt(killer, killReduction);
        reduceDebt(victim, deathReduction);
    }

    private void reduceDebt(PvPPlayer player, long seconds) {
        PlayerData data = core.players().get(player);
        if (seconds == 0 || !isIndebted(player, data)) return;
        data.setPvpDebtSeconds(data.getPvpDebtSeconds() - seconds);
        if (data.getPvpDebtSeconds() == 0) {
            endDebt(player);
        } else {
            core.message(player, "debt-reduced", "%time%", Text.time(data.getPvpDebtSeconds()));
        }
    }

    /** Playtime left until the next cycle that adds debt, or -1 when none ever will. */
    public long secondsUntilForcedPvP(PvPPlayer player) {
        if (debtPerCycle == 0 || !appliesTo(player)) return -1;
        PlayerData data = core.players().get(player);
        long remaining = Math.max(1, cycleSeconds - cycleProgress(data));
        long graceLeft = graceSeconds - data.getTotalPlaytimeSeconds() - remaining;
        if (graceLeft > 0) remaining += (graceLeft + cycleSeconds - 1) / cycleSeconds * cycleSeconds;
        return remaining;
    }
}
