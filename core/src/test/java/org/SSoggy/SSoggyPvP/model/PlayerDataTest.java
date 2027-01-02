package org.SSoggy.SSoggyPvP.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerDataTest {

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
}
