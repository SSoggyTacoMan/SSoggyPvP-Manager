package org.SSoggy.SSoggyPvP.model;

/** Written on the main thread, read by the async save task. */
public class PlayerData {

    /** Marks data saved before cycle progress was stored; it is derived from the totals on first use. */
    public static final long PROGRESS_UNKNOWN = -1;

    private volatile String name;
    private volatile boolean pvpEnabled;
    private volatile long totalPlaytimeSeconds;
    private volatile int processedCycles;
    private volatile long cycleProgressSeconds = PROGRESS_UNKNOWN;
    private volatile long pvpDebtSeconds;
    private volatile boolean scoreboardEnabled = true;
    private volatile int kills;
    private volatile int deaths;
    private volatile int streak;
    private volatile int bestStreak;

    /** The name the player last joined with, or null for data from before 2.3.0. */
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public void setPvpEnabled(boolean pvpEnabled) {
        this.pvpEnabled = pvpEnabled;
    }

    public long getTotalPlaytimeSeconds() {
        return totalPlaytimeSeconds;
    }

    public void setTotalPlaytimeSeconds(long totalPlaytimeSeconds) {
        this.totalPlaytimeSeconds = Math.max(0, totalPlaytimeSeconds);
    }

    public int getProcessedCycles() {
        return processedCycles;
    }

    public void setProcessedCycles(int processedCycles) {
        this.processedCycles = Math.max(0, processedCycles);
    }

    /** Playtime counted towards the next cycle, or {@link #PROGRESS_UNKNOWN}. */
    public long getCycleProgressSeconds() {
        return cycleProgressSeconds;
    }

    public void setCycleProgressSeconds(long cycleProgressSeconds) {
        this.cycleProgressSeconds = cycleProgressSeconds;
    }

    public long getPvpDebtSeconds() {
        return pvpDebtSeconds;
    }

    public void setPvpDebtSeconds(long pvpDebtSeconds) {
        this.pvpDebtSeconds = Math.max(0, pvpDebtSeconds);
    }

    public boolean isScoreboardEnabled() {
        return scoreboardEnabled;
    }

    public void setScoreboardEnabled(boolean scoreboardEnabled) {
        this.scoreboardEnabled = scoreboardEnabled;
    }

    public int getKills() {
        return kills;
    }

    public void setKills(int kills) {
        this.kills = Math.max(0, kills);
    }

    public int getDeaths() {
        return deaths;
    }

    public void setDeaths(int deaths) {
        this.deaths = Math.max(0, deaths);
    }

    /** Players killed since the last death to a player. */
    public int getStreak() {
        return streak;
    }

    public void setStreak(int streak) {
        this.streak = Math.max(0, streak);
        this.bestStreak = Math.max(this.bestStreak, this.streak);
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public void setBestStreak(int bestStreak) {
        this.bestStreak = Math.max(0, bestStreak);
    }
}
