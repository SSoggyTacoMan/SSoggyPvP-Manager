package org.SSoggy.SSoggyPvP.debt;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;

class PlaytimeDebtEngineTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    /** Mutable test clock driven in milliseconds. */
    private static final class TestClock extends Clock {
        private final AtomicLong millis = new AtomicLong();

        void advanceSeconds(long seconds) {
            millis.addAndGet(seconds * 1000L);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
        @Override public long millis() { return millis.get(); }
    }

    private static DebtSettings settings(long cycle, long forced, long max, long grace,
                                         boolean soloAccumulate, boolean soloForced, long reminder) {
        return new DebtSettings(cycle, forced, max, grace, soloAccumulate, soloForced, reminder);
    }

    @Test
    void accumulatesOneSecondPerTickAndGrantsDebtAtMinuteBoundary() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, true, 0), new TestClock());
        PlayerData data = new PlayerData();

        PlaytimeDebtEngine.TickResult first = engine.tick(PLAYER, data, false, 1);
        assertTrue(first.playtimeAccumulated());
        assertEquals(1, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getPvpDebtSeconds());

        for (int i = 0; i < 58; i++) engine.tick(PLAYER, data, false, 1);
        assertEquals(59, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getProcessedCycles());

        PlaytimeDebtEngine.TickResult boundary = engine.tick(PLAYER, data, false, 1);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles());
        assertEquals(29, data.getPvpDebtSeconds()); // added 30s then decremented once this same tick
        assertTrue(boundary.debtStarted());
        assertTrue(boundary.countdownActive());
    }

    @Test
    void soloAccumulateFalseOnlyAccumulatesWithTwoPlayers() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, false, false, 0), new TestClock());
        PlayerData data = new PlayerData();

        for (int i = 0; i < 10; i++) {
            PlaytimeDebtEngine.TickResult r = engine.tick(PLAYER, data, false, 1);
            assertFalse(r.playtimeAccumulated());
        }
        assertEquals(0, data.getTotalPlaytimeSeconds());

        engine.tick(PLAYER, data, false, 2);
        assertEquals(1, data.getTotalPlaytimeSeconds());
    }

    @Test
    void soloForcedFalsePausesDebtCountdownAndSoloForcedTrueCountsDown() {
        PlaytimeDebtEngine paused = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, false, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setPvpDebtSeconds(10);

        PlaytimeDebtEngine.TickResult r1 = paused.tick(PLAYER, data, false, 1);
        assertEquals(10, data.getPvpDebtSeconds());
        assertFalse(r1.countdownActive());
        assertFalse(r1.debtEnded());

        PlaytimeDebtEngine.TickResult r2 = paused.tick(PLAYER, data, false, 2);
        assertEquals(9, data.getPvpDebtSeconds());
        assertTrue(r2.countdownActive());

        PlaytimeDebtEngine forced = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, true, 0), new TestClock());
        PlayerData soloData = new PlayerData();
        soloData.setPvpDebtSeconds(2);
        PlaytimeDebtEngine.TickResult e1 = forced.tick(PLAYER, soloData, false, 1);
        assertEquals(1, soloData.getPvpDebtSeconds());
        assertFalse(e1.debtEnded());
        PlaytimeDebtEngine.TickResult e2 = forced.tick(PLAYER, soloData, false, 1);
        assertEquals(0, soloData.getPvpDebtSeconds());
        assertTrue(e2.debtEnded());
    }

    @Test
    void bypassGrantsNoDebtAndDoesNotDrainExistingDebt() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, true, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(59);

        PlaytimeDebtEngine.TickResult r = engine.tick(PLAYER, data, true, 5);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles(), "cycle is still consumed while bypassing");
        assertEquals(0, data.getPvpDebtSeconds());
        assertFalse(r.debtStarted());
        assertFalse(r.debtEnded());

        data.setPvpDebtSeconds(30);
        engine.tick(PLAYER, data, true, 5);
        assertEquals(30, data.getPvpDebtSeconds(), "bypass does not tick down or grant debt");
    }

    @Test
    void graceConsumesCyclesWithoutDebtThenAppliesAfterGrace() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 120, true, false, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(59);

        engine.tick(PLAYER, data, false, 2);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles());
        assertEquals(0, data.getPvpDebtSeconds());

        data.setTotalPlaytimeSeconds(119);
        PlaytimeDebtEngine.TickResult after = engine.tick(PLAYER, data, false, 2);
        assertEquals(120, data.getTotalPlaytimeSeconds());
        assertEquals(2, data.getProcessedCycles());
        assertEquals(29, data.getPvpDebtSeconds()); // 30s granted then 1s counted down
        assertTrue(after.debtStarted());
    }

    @Test
    void extendsDebtWhenCrossingAnotherCycleAndRespectsCap() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 40, 0, true, true, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(59);

        PlaytimeDebtEngine.TickResult first = engine.tick(PLAYER, data, false, 2);
        assertTrue(first.debtStarted());
        assertEquals(29, data.getPvpDebtSeconds()); // 30s granted then 1s counted down

        data.setTotalPlaytimeSeconds(119);
        data.setPvpDebtSeconds(35);
        PlaytimeDebtEngine.TickResult second = engine.tick(PLAYER, data, false, 2);
        // 35 + 30 capped at 40, then one second counts down -> 39
        assertEquals(39, data.getPvpDebtSeconds());
        assertTrue(second.debtExtended());
        assertFalse(second.debtStarted());

        // cap reached completely: no extension announcement flag
        PlaytimeDebtEngine capped = new PlaytimeDebtEngine(
                settings(60, 1200, 10, 0, true, false, 0), new TestClock());
        PlayerData cappedData = new PlayerData();
        cappedData.setPvpDebtSeconds(10);
        cappedData.setTotalPlaytimeSeconds(59);
        PlaytimeDebtEngine.TickResult cappedR = capped.tick(PLAYER, cappedData, false, 1);
        assertEquals(10, cappedData.getPvpDebtSeconds());
        assertFalse(cappedR.debtExtended());
        assertFalse(cappedR.debtStarted());
    }

    @Test
    void zeroRatioAddsNoDebtAndNoEvents() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 0, 0, 0, true, true, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(59);

        PlaytimeDebtEngine.TickResult r = engine.tick(PLAYER, data, false, 2);
        assertEquals(1, data.getProcessedCycles());
        assertEquals(0, data.getPvpDebtSeconds());
        assertFalse(r.debtStarted());
        assertFalse(r.debtEnded());
    }

    @Test
    void multipleMissedCyclesAddMultipleDebtChunks() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, false, 0), new TestClock());
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(179); // 3 cycles missed at 60/120/180

        PlaytimeDebtEngine.TickResult r = engine.tick(PLAYER, data, false, 1);
        assertEquals(180, data.getTotalPlaytimeSeconds());
        assertEquals(3, data.getProcessedCycles());
        assertEquals(90, data.getPvpDebtSeconds());
        assertTrue(r.debtStarted());
    }

    @Test
    void chatReminderUsesInjectedClockAndClearsOnQuit() {
        TestClock clock = new TestClock();
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, false, 5), clock);
        PlayerData data = new PlayerData();
        data.setPvpDebtSeconds(100);

        // epoch second 0: last=0, 0-0 < 5 -> not due
        assertFalse(engine.tick(PLAYER, data, false, 1).reminderDue());
        clock.advanceSeconds(4);
        assertFalse(engine.tick(PLAYER, data, false, 1).reminderDue());
        clock.advanceSeconds(1); // t=5 -> due
        assertTrue(engine.tick(PLAYER, data, false, 1).reminderDue());
        clock.advanceSeconds(4); // t=9 -> not due
        assertFalse(engine.tick(PLAYER, data, false, 1).reminderDue());
        clock.advanceSeconds(1); // t=10 -> due
        assertTrue(engine.tick(PLAYER, data, false, 1).reminderDue());

        engine.clearPlayer(PLAYER);
        clock.advanceSeconds(1);
        // cleared timestamp behaves as 0, so t=11 is immediately due again
        assertTrue(engine.tick(PLAYER, data, false, 1).reminderDue());
        // other players have independent reminder state
        PlayerData otherData = new PlayerData();
        otherData.setPvpDebtSeconds(10);
        clock.advanceSeconds(1); // t=12 for other with last=0 -> due (>=5)
        assertTrue(engine.tick(OTHER, otherData, false, 1).reminderDue());
    }

    @Test
    void longOfflineGapAndSleepSkipDoNotChangeDebtOrPlaytimeWithoutTicks() {
        TestClock clock = new TestClock();
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(
                settings(60, 30, 0, 0, true, true, 0), clock);
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(30);
        data.setPvpDebtSeconds(45);

        clock.advanceSeconds(48L * 3600L); // 48 hours offline / a sleep time-skip

        assertEquals(30, data.getTotalPlaytimeSeconds());
        assertEquals(45, data.getPvpDebtSeconds());

        engine.clearPlayer(PLAYER); // quit cleanup must not touch stored debt
        assertEquals(45, data.getPvpDebtSeconds());

        PlaytimeDebtEngine.TickResult resumed = engine.tick(PLAYER, data, false, 2);
        assertEquals(31, data.getTotalPlaytimeSeconds());
        assertEquals(44, data.getPvpDebtSeconds());
        assertFalse(resumed.debtEnded());
    }

    @Test
    void debtSettingsNormalizeInvalidRanges() {
        DebtSettings s = new DebtSettings(-10, -5, -3, -2, true, true, -9);
        assertEquals(3600, s.cycleSeconds());
        assertEquals(0, s.forcedDebtSeconds());
        assertEquals(0, s.maxDebtSeconds());
        assertEquals(0, s.graceSeconds());
        assertEquals(0, s.chatReminderIntervalSeconds());
    }

    @Test
    void noDebtEventsWhenBypassedOrZeroPlaytimeEdge() {
        PlaytimeDebtEngine engine = new PlaytimeDebtEngine(DebtSettings.defaults(), new TestClock());
        PlayerData data = new PlayerData();
        PlaytimeDebtEngine.TickResult r = engine.tick(PLAYER, data, false, 1);
        assertTrue(r.playtimeAccumulated());
        assertEquals(1, data.getTotalPlaytimeSeconds());
        assertFalse(r.debtStarted());
        assertFalse(r.debtExtended());
        assertFalse(r.debtEnded());
    }
}
