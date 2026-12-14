package org.SSoggy.SSoggyPvP.debt;

/**
 * Pure, Bukkit-free settings for the playtime debt engine.
 * Values are normalized here so the core logic never sees invalid ranges.
 */
public record DebtSettings(
        long cycleSeconds,
        long forcedDebtSeconds,
        long maxDebtSeconds,
        long graceSeconds,
        boolean soloAccumulate,
        boolean soloForced,
        long chatReminderIntervalSeconds) {

    public DebtSettings {
        if (cycleSeconds <= 0) cycleSeconds = 3600L;
        if (forcedDebtSeconds < 0) forcedDebtSeconds = 0L;
        if (maxDebtSeconds < 0) maxDebtSeconds = 0L;
        if (graceSeconds < 0) graceSeconds = 0L;
        if (chatReminderIntervalSeconds < 0) chatReminderIntervalSeconds = 0L;
    }

    public static DebtSettings defaults() {
        return new DebtSettings(3600L, 1200L, 0L, 0L, true, false, 0L);
    }
}
