package org.SSoggy.SSoggyPvP.model;

/** Written on the main thread, read by the async save task. */
public class PlayerData {

    /** Marks data saved before cycle progress was stored; it is derived from the totals on first use. */
    public static final long PROGRESS_UNKNOWN = -1;

    private volatile boolean pvpEnabled;
    private volatile long totalPlaytimeSeconds;
    private volatile int processedCycles;
    private volatile long cycleProgressSeconds = PROGRESS_UNKNOWN;
    private volatile long pvpDebtSeconds;
    private volatile boolean scoreboardEnabled = true;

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
}
