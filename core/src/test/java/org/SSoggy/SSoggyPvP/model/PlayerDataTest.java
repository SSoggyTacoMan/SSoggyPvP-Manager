package org.SSoggy.SSoggyPvP.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerDataTest {

    @Test
    void newDataHasSafeDefaults() {
        PlayerData data = new PlayerData();

        assertNull(data.getName());
        assertFalse(data.isPvpEnabled());
        assertEquals(0L, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getProcessedCycles());
        assertEquals(PlayerData.PROGRESS_UNKNOWN, data.getCycleProgressSeconds());
        assertEquals(0L, data.getPvpDebtSeconds());
        assertTrue(data.isScoreboardEnabled());
        assertEquals(0, data.getKills());
        assertEquals(0, data.getDeaths());
        assertEquals(0, data.getStreak());
        assertEquals(0, data.getBestStreak());
    }

    @Test
    void settersStoreOrdinaryValues() {
        PlayerData data = new PlayerData();
        data.setName("Alice");
        data.setPvpEnabled(true);
        data.setTotalPlaytimeSeconds(1200);
        data.setProcessedCycles(3);
        data.setCycleProgressSeconds(45);
        data.setPvpDebtSeconds(90);
        data.setScoreboardEnabled(false);
        data.setKills(4);
        data.setDeaths(2);
        data.setStreak(3);
        data.setBestStreak(7);

        assertEquals("Alice", data.getName());
        assertTrue(data.isPvpEnabled());
        assertEquals(1200L, data.getTotalPlaytimeSeconds());
        assertEquals(3, data.getProcessedCycles());
        assertEquals(45L, data.getCycleProgressSeconds());
        assertEquals(90L, data.getPvpDebtSeconds());
        assertFalse(data.isScoreboardEnabled());
        assertEquals(4, data.getKills());
        assertEquals(2, data.getDeaths());
        assertEquals(3, data.getStreak());
        assertEquals(7, data.getBestStreak());
    }

    @Test
    void negativeCountersAreClampedToZero() {
        PlayerData data = new PlayerData();
        data.setTotalPlaytimeSeconds(-10);
        data.setProcessedCycles(-2);
        data.setPvpDebtSeconds(-5);
        data.setKills(-1);
        data.setDeaths(-2);
        data.setStreak(-3);
        data.setBestStreak(-4);

        assertEquals(0L, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getProcessedCycles());
        assertEquals(0L, data.getPvpDebtSeconds());
        assertEquals(0, data.getKills());
        assertEquals(0, data.getDeaths());
        assertEquals(0, data.getStreak());
        assertEquals(0, data.getBestStreak());
    }

    @Test
    void streakUpdatesDoNotLowerBestStreak() {
        PlayerData data = new PlayerData();
        data.setStreak(4);
        data.setStreak(2);

        assertEquals(2, data.getStreak());
        assertEquals(4, data.getBestStreak());

        data.setStreak(-1);
        assertEquals(0, data.getStreak());
        assertEquals(4, data.getBestStreak());

        data.setBestStreak(9);
        assertEquals(9, data.getBestStreak());
        data.setBestStreak(-2);
        assertEquals(0, data.getBestStreak());
    }

    @Test
    void cycleProgressCanBeSetToZeroOrUnknown() {
        PlayerData data = new PlayerData();
        assertEquals(PlayerData.PROGRESS_UNKNOWN, data.getCycleProgressSeconds());

        data.setCycleProgressSeconds(0);
        assertEquals(0L, data.getCycleProgressSeconds());
        data.setCycleProgressSeconds(PlayerData.PROGRESS_UNKNOWN);
        assertEquals(PlayerData.PROGRESS_UNKNOWN, data.getCycleProgressSeconds());
    }
}
