package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;

class PlaytimeManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer player;
    private PlayerData data;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Steve");
        data = server.data(player);
        configure("minutes-per-cycle", 1);
        configure("forced-seconds", 30);
    }

    private void configure(String key, Object value) {
        server.set("playtime." + key, value);
    }

    private void tick(int seconds) {
        server.seconds(seconds);
    }

    @Test
    void finishedCycleAddsDebt() {
        tick(59);
        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, server.core.playtime().secondsUntilForcedPvP(player));

        tick(1);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles());
        assertEquals(30, data.getPvpDebtSeconds()); // alone, so it does not count down yet
        assertTrue(player.readChat().contains("forced on for 30s"));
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
        assertTrue(player.readChat().contains("forced PvP is over"));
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
        assertEquals(598, server.core.playtime().secondsUntilForcedPvP(player));
    }

    @Test
    void lengtheningTheCycleDoesNotSuspendForcedPvP() {
        data.setTotalPlaytimeSeconds(6000);
        data.setProcessedCycles(100);
        tick(1);

        configure("minutes-per-cycle", 2);

        assertEquals(119, server.core.playtime().secondsUntilForcedPvP(player));
        tick(119);
        assertEquals(30, data.getPvpDebtSeconds());
    }

    @Test
    void progressOfOldDataIsDerivedFromTheTotal() {
        data.setTotalPlaytimeSeconds(170); // two cycles and 50 seconds
        data.setProcessedCycles(2);
        assertEquals(10, server.core.playtime().secondsUntilForcedPvP(player));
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
        assertEquals(-1, server.core.playtime().secondsUntilForcedPvP(player));
        assertEquals(List.of(), player.chat);
    }

    @Test
    void gracePeriodSkipsEarlyCyclesAndTheCountdownKnows() {
        configure("new-player-grace-minutes", 3);
        assertEquals(180, server.core.playtime().secondsUntilForcedPvP(player));
        tick(179);
        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, server.core.playtime().secondsUntilForcedPvP(player));
        tick(1);
        assertEquals(30, data.getPvpDebtSeconds());
    }

    @Test
    void bypassCountsPlaytimeWithoutDebt() {
        player.permissions.add(PvPCore.BYPASS_PERMISSION);
        tick(60);
        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(0, data.getPvpDebtSeconds());
    }

    @Test
    void disabledWorldPausesEverything() {
        server.join("Alex");
        data.setPvpDebtSeconds(20);
        configure("disabled-worlds", List.of("Lobby"));
        player.world = "lobby";

        tick(5);
        assertEquals(20, data.getPvpDebtSeconds());
        assertEquals(0, data.getTotalPlaytimeSeconds());
        assertFalse(server.state(player).isForced());

        player.world = "world";
        tick(5);
        assertEquals(15, data.getPvpDebtSeconds());
        assertTrue(server.state(player).isForced());
    }

    @Test
    void turnedOffKeepsDebtButForcesNobody() {
        data.setPvpDebtSeconds(20);
        configure("enabled", false);
        tick(70);
        assertEquals(20, data.getPvpDebtSeconds());
        assertFalse(server.state(player).isForced());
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

        player.yaw = 90;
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
        FakePlayer victim = server.join("Alex");
        configure("kill-reduces-debt-seconds", 60);
        configure("death-reduces-debt-seconds", 100);
        data.setPvpDebtSeconds(90);
        server.data(victim).setPvpDebtSeconds(80);

        server.core.onDeath(victim, player);

        assertEquals(30, data.getPvpDebtSeconds());
        assertTrue(player.readChat().contains("reduced your forced PvP to 30s"));
        assertEquals(0, server.data(victim).getPvpDebtSeconds());
        assertTrue(victim.readChat().contains("forced PvP is over"));
    }

    @Test
    void legacyKeysStillWork() throws IOException {
        Files.writeString(folder.toPath().resolve("config.yml"), "playtime:\n  hours-per-cycle: 2\n  forced-minutes: 5\n");
        server.core.reload();
        assertEquals(7200, server.core.playtime().secondsUntilForcedPvP(player));
        data.setCycleProgressSeconds(7199);
        tick(1);
        assertEquals(300, data.getPvpDebtSeconds());
    }

    @Test
    void capLimitsCyclesButKeepsDebtSetByAnAdmin() {
        configure("max-debt-seconds", 40);
        tick(120);
        assertEquals(40, data.getPvpDebtSeconds());
        assertTrue(player.readChat().contains("extended to 40s"));

        data.setPvpDebtSeconds(500);
        tick(60);
        assertEquals(500, data.getPvpDebtSeconds());
        assertEquals("", player.readChat());
    }

    @Test
    void hidingInASafeZonePausesDebt() {
        server.join("Alex");
        server.zone("spawn", PvPZone.Type.SAFE);
        data.setPvpDebtSeconds(20);
        TestServer.enterZone(player);
        tick(5);
        assertEquals(20, data.getPvpDebtSeconds());
        assertEquals("Forced PvP paused | 20s", player.actionBar);
    }

    @Test
    void chatReminderWaitsForItsInterval() {
        configure("chat-reminder-interval", 10);
        tick(3); // the reminder after joining is a different one
        data.setPvpDebtSeconds(100);
        tick(9);
        assertEquals(List.of(), player.chat);
        tick(11);
        assertEquals(2, player.chat.size());
    }

    @Test
    void bossBarFollowsDebtAndReload() {
        server.join("Alex");
        data.setPvpDebtSeconds(60);
        tick(30);
        assertEquals("Forced PvP - 30s remaining", player.bars.get(Bar.DEBT).title());
        assertEquals(30f / 59, player.bars.get(Bar.DEBT).progress());
        configure("bossbar.color", "BLUE");
        tick(1);
        assertEquals(BarColor.BLUE, player.bars.get(Bar.DEBT).color());
        configure("bossbar.enabled", false);
        tick(1);
        assertFalse(player.bars.containsKey(Bar.DEBT));
    }

    @Test
    void newDebtRightAfterOldDebtStartsWithAFullBar() {
        server.join("Alex");
        data.setPvpDebtSeconds(59);
        tick(60); // the old debt ends on second 59, the first cycle ends on second 60
        assertEquals(29, data.getPvpDebtSeconds());
        assertEquals(29f / 30, player.bars.get(Bar.DEBT).progress());
    }

    @Test
    void invalidNumbersFallBackWithAWarning() {
        configure("minutes-per-cycle", 0);
        assertEquals(3600, server.core.playtime().secondsUntilForcedPvP(player));
        assertTrue(server.log.stream().anyMatch(line -> line.contains("playtime.minutes-per-cycle")), server.log::toString);
    }
}
