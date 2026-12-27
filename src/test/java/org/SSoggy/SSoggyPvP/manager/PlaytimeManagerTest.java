package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;

import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PlaytimeManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private Player player;
    private PlayerData data;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Steve");
        data = server.data(player);
        configure("minutes-per-cycle", 1);
        configure("forced-seconds", 30);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void configure(String key, Object value) {
        server.config.set("playtime." + key, value);
        server.playtime.loadConfigValues();
    }

    private void tick(int seconds) {
        for (int i = 0; i < seconds; i++) server.playtime.tick();
    }

    @Test
    void finishedCycleAddsDebt() {
        tick(59);
        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, server.playtime.getSecondsUntilForcedPvP(player));

        tick(1);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles());
        assertEquals(30, data.getPvpDebtSeconds()); // alone, so it does not count down yet
        verify(player).sendMessage(contains("forced on for §f30s"));
    }

    @Test
    void debtCountsDownOnlyWithCompany() {
        data.setPvpDebtSeconds(10);
        tick(3);
        assertEquals(10, data.getPvpDebtSeconds());

        server.join("Alex");
        tick(3);
        assertEquals(7, data.getPvpDebtSeconds());

        configure("min-players", 3);
        tick(3);
        assertEquals(7, data.getPvpDebtSeconds());

        configure("solo-forced", true);
        tick(7);
        assertEquals(0, data.getPvpDebtSeconds());
        verify(player).sendMessage(contains("forced PvP is over"));
    }

    @Test
    void soloAccumulateOff() {
        configure("solo-accumulate", false);
        tick(5);
        assertEquals(0, data.getTotalPlaytimeSeconds());
        server.join("Alex");
        tick(5);
        assertEquals(5, data.getTotalPlaytimeSeconds());
    }

    @Test
    void shorteningTheCycleDoesNotDumpDebtOnExistingPlayers() {
        // 100 hours played, 100 one-hour cycles already handled
        configure("minutes-per-cycle", 60);
        data.setTotalPlaytimeSeconds(360_000);
        data.setProcessedCycles(100);
        tick(1);

        configure("minutes-per-cycle", 10);
        tick(1);

        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(598, server.playtime.getSecondsUntilForcedPvP(player));
    }

    @Test
    void lengtheningTheCycleDoesNotSuspendForcedPvP() {
        data.setTotalPlaytimeSeconds(6000);
        data.setProcessedCycles(100);
        tick(1);

        configure("minutes-per-cycle", 2);

        assertEquals(119, server.playtime.getSecondsUntilForcedPvP(player));
        tick(119);
        assertEquals(30, data.getPvpDebtSeconds());
    }

    @Test
    void progressOfOldDataIsDerivedFromTheTotal() {
        data.setTotalPlaytimeSeconds(170); // two cycles and 50 seconds
        data.setProcessedCycles(2);
        assertEquals(10, server.playtime.getSecondsUntilForcedPvP(player));
        tick(10);
        assertEquals(30, data.getPvpDebtSeconds());
        assertEquals(3, data.getProcessedCycles());
    }

    @Test
    void ratioReplacesForcedSeconds() {
        configure("minutes-per-cycle", 2);
        configure("debt-ratio-seconds-per-minute", 5);
        tick(120);
        assertEquals(10, data.getPvpDebtSeconds());
    }

    @Test
    void ratioOfZeroNeverForcesOrAnnounces() {
        configure("debt-ratio-seconds-per-minute", 0);
        tick(60);
        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(-1, server.playtime.getSecondsUntilForcedPvP(player));
        verify(player, never()).sendMessage(anyString());
    }

    @Test
    void legacyKeysStillWork() {
        server.config.set("playtime", null);
        server.config.set("playtime.hours-per-cycle", 2);
        server.config.set("playtime.forced-minutes", 5);
        server.playtime.loadConfigValues();

        assertEquals(7200, server.playtime.getSecondsUntilForcedPvP(player));
        data.setCycleProgressSeconds(7199);
        tick(1);
        assertEquals(300, data.getPvpDebtSeconds());
    }

    @Test
    void capLimitsCyclesButKeepsDebtSetByAnAdmin() {
        configure("max-debt-seconds", 40);
        tick(120);
        assertEquals(40, data.getPvpDebtSeconds());
        verify(player, times(1)).sendMessage(contains("extended"));

        data.setPvpDebtSeconds(500);
        tick(60);
        assertEquals(500, data.getPvpDebtSeconds());
        verify(player, times(1)).sendMessage(contains("extended"));
    }

    @Test
    void gracePeriodSkipsEarlyCyclesAndTheCountdownKnows() {
        configure("new-player-grace-minutes", 3);
        assertEquals(180, server.playtime.getSecondsUntilForcedPvP(player));
        tick(179);
        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, server.playtime.getSecondsUntilForcedPvP(player));
        tick(1);
        assertEquals(30, data.getPvpDebtSeconds());
    }

    @Test
    void bypassCountsPlaytimeWithoutDebt() {
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(true);
        tick(60);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getPvpDebtSeconds());
    }

    @Test
    void disabledWorldPausesEverything() {
        server.join("Alex");
        data.setPvpDebtSeconds(20);
        configure("disabled-worlds", List.of("Lobby"));
        TestServer.place(player, TestServer.world("lobby"), 0, 0, 0);

        tick(5);
        assertEquals(20, data.getPvpDebtSeconds());
        assertEquals(0, data.getTotalPlaytimeSeconds());
        assertFalse(server.pvp.isForcedPvP(player));

        TestServer.place(player, server.world, 0, 0, 0);
        tick(5);
        assertEquals(15, data.getPvpDebtSeconds());
        assertTrue(server.pvp.isForcedPvP(player));
    }

    @Test
    void turnedOffKeepsDebtButForcesNobody() {
        data.setPvpDebtSeconds(20);
        configure("enabled", false);
        tick(70);
        assertEquals(20, data.getPvpDebtSeconds());
        assertFalse(server.pvp.isForcedPvP(player));
    }

    @Test
    void afkPlayersNeitherEarnNorServeDebt() {
        server.join("Alex");
        configure("minutes-per-cycle", 60);
        configure("afk-minutes", 1);
        data.setPvpDebtSeconds(500);
        tick(100);
        assertEquals(59, data.getTotalPlaytimeSeconds());
        assertEquals(441, data.getPvpDebtSeconds());

        when(player.getLocation()).thenReturn(new Location(server.world, 0, 64, 0, 90f, 10f));
        tick(1);
        assertEquals(440, data.getPvpDebtSeconds());
    }

    @Test
    void accumulateWhileForcedOff() {
        configure("accumulate-while-forced", false);
        data.setPvpDebtSeconds(5);
        tick(5);
        assertEquals(0, data.getTotalPlaytimeSeconds());
    }

    @Test
    void fightingReducesDebt() {
        Player victim = server.join("Alex");
        configure("kill-reduces-debt-seconds", 60);
        configure("death-reduces-debt-seconds", 100);
        data.setPvpDebtSeconds(90);
        server.data(victim).setPvpDebtSeconds(80);

        server.playtime.handlePvPKill(player, victim);

        assertEquals(30, data.getPvpDebtSeconds());
        verify(player).sendMessage(contains("reduced your forced PvP to §f30s"));
        assertEquals(0, server.data(victim).getPvpDebtSeconds());
        verify(victim).sendMessage(contains("forced PvP is over"));
    }

    @Test
    void chatReminderWaitsForItsInterval() {
        configure("chat-reminder-interval", 10);
        data.setPvpDebtSeconds(100);
        tick(9);
        verify(player, never()).sendMessage(anyString());
        tick(11);
        verify(player, times(2)).sendMessage(contains("remaining"));
    }

    @Test
    void bossBarFollowsDebtReloadAndQuit() {
        server.join("Alex");
        data.setPvpDebtSeconds(60);
        tick(30);
        BossBar bar = server.bossBars.get(0);
        assertEquals(1, server.bossBars.size());
        verify(bar).addPlayer(player);
        verify(bar).setProgress(30.0 / 59);

        configure("bossbar.color", "BLUE");
        tick(1);
        verify(bar).setColor(BarColor.BLUE);

        configure("bossbar.enabled", false);
        tick(1);
        verify(bar).removeAll();

        configure("bossbar.enabled", true);
        tick(1);
        server.playtime.handleQuit(player.getUniqueId());
        verify(server.bossBars.get(1)).removeAll();
    }

    @Test
    void newDebtRightAfterOldDebtStartsWithAFullBar() {
        server.join("Alex");
        data.setPvpDebtSeconds(59);
        tick(60); // the old debt ends on tick 59, the first cycle ends on tick 60
        assertEquals(29, data.getPvpDebtSeconds());
        verify(server.bossBars.get(1)).setProgress(29.0 / 30);
    }

    @Test
    void stoppingRemovesEveryBar() {
        data.setPvpDebtSeconds(60);
        tick(1);
        server.playtime.stop();
        verify(server.bossBars.get(0)).removeAll();
    }

    @Test
    void invalidNumbersFallBackWithAWarning() {
        configure("minutes-per-cycle", 0);
        assertEquals(3600, server.playtime.getSecondsUntilForcedPvP(player));
        assertTrue(server.log.stream().anyMatch(line -> line.contains("playtime.minutes-per-cycle")), server.log::toString);
    }

    @Test
    void saveIntervalOfZeroDoesNotSaveEveryTick() {
        server.config.set("save-interval", 0);
        server.playtime.start();
        verify(server.scheduler).runTaskTimerAsynchronously(eq(server.plugin), any(Runnable.class), eq(6000L), eq(6000L));
    }
}
