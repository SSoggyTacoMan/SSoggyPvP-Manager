package org.SSoggy.SSoggyPvP.debt;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.SSoggy.SSoggyPvP.model.PlayerData;

/**
 * Pure playtime/debt state machine. One call to {@link #tick} represents one second
 * of game time. It only touches {@link PlayerData} and the injected {@link Clock},
 * making it fully unit-testable without a Bukkit server.
 */
public final class PlaytimeDebtEngine {

    public record TickResult(
            boolean playtimeAccumulated,
            boolean debtStarted,
            boolean debtExtended,
            boolean debtEnded,
            long debtSeconds,
            boolean countdownActive,
            boolean reminderDue) {}

    private final DebtSettings settings;
    private final Clock clock;
    private final Map<UUID, Long> lastReminderSecond = new ConcurrentHashMap<>();

    public PlaytimeDebtEngine(DebtSettings settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    public DebtSettings getSettings() {
        return settings;
    }

    /**
     * Advances one player's playtime/debt by one tick (one second).
     *
     * @param playerId          player UUID used for per-player reminder timestamps
     * @param data              mutable player state
     * @param bypass            whether the player has the bypass permission
     * @param onlinePlayerCount total players currently online
     */
    public TickResult tick(UUID playerId, PlayerData data, boolean bypass, int onlinePlayerCount) {
        boolean accumulated = false;
        if (settings.soloAccumulate() || onlinePlayerCount >= 2) {
            data.setTotalPlaytimeSeconds(safeAdd(data.getTotalPlaytimeSeconds(), 1L));
            accumulated = true;
        }

        boolean started = false;
        boolean extended = false;
        if (settings.cycleSeconds() > 0) {
            long currentCycles = data.getTotalPlaytimeSeconds() / settings.cycleSeconds();
            long processedCycles = data.getProcessedCycles();
            if (currentCycles > processedCycles) {
                long newCycles = currentCycles - processedCycles;
                data.setProcessedCycles((int) Math.min(Integer.MAX_VALUE, currentCycles));

                boolean inGrace = settings.graceSeconds() > 0
                        && data.getTotalPlaytimeSeconds() < settings.graceSeconds();
                if (!inGrace && !bypass) {
                    long oldDebt = data.getPvpDebtSeconds();
                    long newDebt = safeAdd(oldDebt, safeMul(newCycles, settings.forcedDebtSeconds()));
                    if (settings.maxDebtSeconds() > 0L) {
                        newDebt = Math.min(newDebt, settings.maxDebtSeconds());
                    }
                    data.setPvpDebtSeconds(newDebt);
                    if (newDebt > oldDebt) {
                        if (oldDebt > 0L) extended = true;
                        else started = true;
                    }
                }
            }
        }

        boolean ended = false;
        boolean reminderDue = false;
        boolean countdownActive = false;

        if (data.getPvpDebtSeconds() > 0L && !bypass) {
            boolean decreasing = settings.soloForced() || onlinePlayerCount >= 2;
            countdownActive = decreasing;
            if (decreasing) {
                data.setPvpDebtSeconds(data.getPvpDebtSeconds() - 1L);
            }
            if (data.getPvpDebtSeconds() <= 0L) {
                data.setPvpDebtSeconds(0L);
                ended = true;
                lastReminderSecond.remove(playerId);
            } else if (chatReminderDue(playerId)) {
                reminderDue = true;
            }
        }

        return new TickResult(accumulated, started, extended, ended,
                data.getPvpDebtSeconds(), countdownActive, reminderDue);
    }

    private boolean chatReminderDue(UUID playerId) {
        if (settings.chatReminderIntervalSeconds() <= 0L) return false;
        long nowSecond = Math.floorDiv(clock.millis(), 1000L);
        long last = lastReminderSecond.getOrDefault(playerId, 0L);
        if (nowSecond - last >= settings.chatReminderIntervalSeconds()) {
            lastReminderSecond.put(playerId, nowSecond);
            return true;
        }
        return false;
    }

    public void clearPlayer(UUID playerId) {
        lastReminderSecond.remove(playerId);
    }

    public void clearAll() {
        lastReminderSecond.clear();
    }

    private static long safeAdd(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException e) {
            return b >= 0 ? Long.MAX_VALUE : Long.MIN_VALUE;
        }
    }

    private static long safeMul(long a, long b) {
        try {
            return Math.multiplyExact(a, b);
        } catch (ArithmeticException e) {
            return (a >= 0) == (b >= 0) ? Long.MAX_VALUE : Long.MIN_VALUE;
        }
    }
}
