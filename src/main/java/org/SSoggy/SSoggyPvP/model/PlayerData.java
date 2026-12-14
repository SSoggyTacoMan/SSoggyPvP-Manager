package org.SSoggy.SSoggyPvP.model;

public class PlayerData {

    private volatile boolean pvpEnabled;
    private volatile long totalPlaytimeSeconds;
    private volatile int processedCycles;   // how many cycles converted to debt
    private volatile long pvpDebtSeconds;
    private volatile boolean scoreboardEnabled;

    public PlayerData() {
        this.pvpEnabled = false;
        this.totalPlaytimeSeconds = 0;
        this.processedCycles = 0;
        this.pvpDebtSeconds = 0;
        this.scoreboardEnabled = true;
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
        this.totalPlaytimeSeconds = totalPlaytimeSeconds;
    }

    public int getProcessedCycles() {
        return processedCycles;
    }

    public void setProcessedCycles(int processedCycles) {
        this.processedCycles = processedCycles;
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
