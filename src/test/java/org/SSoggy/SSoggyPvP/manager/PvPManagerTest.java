package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PvPManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private Player player;
    private long now = 1_000_000;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Steve");
        server.pvp.setClock(() -> now);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void savedDataComesBackUnchanged() {
        PlayerData data = server.data(player);
        data.setPvpEnabled(true);
        data.setTotalPlaytimeSeconds(5000);
        data.setProcessedCycles(1);
        data.setCycleProgressSeconds(1400);
        data.setPvpDebtSeconds(77);
        data.setScoreboardEnabled(false);
        server.pvp.saveData();

        PvPManager reloaded = new PvPManager(server.plugin);
        reloaded.loadData();
        PlayerData loaded = reloaded.getPlayerData(player.getUniqueId());

        assertTrue(loaded.isPvpEnabled());
        assertEquals(5000, loaded.getTotalPlaytimeSeconds());
        assertEquals(1, loaded.getProcessedCycles());
        assertEquals(1400, loaded.getCycleProgressSeconds());
        assertEquals(77, loaded.getPvpDebtSeconds());
        assertFalse(loaded.isScoreboardEnabled());
        assertFalse(new File(folder, "playerdata.yml.tmp").exists());
    }

    @Test
    void dataFrom22LoadsWithoutTheNewFields() throws IOException {
        Files.writeString(folder.toPath().resolve("playerdata.yml"), """
                players:
                  not-a-uuid:
                    pvp-enabled: true
                  %s:
                    pvp-enabled: true
                    total-playtime-seconds: 50
                    processed-cycles: 0
                    pvp-debt-seconds: 10
                """.formatted(player.getUniqueId()));

        server.pvp.loadData();

        assertEquals(1, server.pvp.getTrackedPlayerCount());
        PlayerData data = server.data(player);
        assertTrue(data.isPvpEnabled());
        assertTrue(data.isScoreboardEnabled());
        assertEquals(PlayerData.PROGRESS_UNKNOWN, data.getCycleProgressSeconds());
        assertTrue(server.log.stream().anyMatch(line -> line.contains("not-a-uuid")));
    }

    @Test
    void brokenFileIsBackedUpBeforeItIsReplaced() throws IOException {
        String broken = "players:\n  \"unclosed: {{{\n";
        Files.writeString(folder.toPath().resolve("playerdata.yml"), broken);

        server.pvp.loadData();
        server.pvp.saveData();

        File[] backups = folder.listFiles((dir, name) -> name.startsWith("playerdata.yml.broken-"));
        assertEquals(1, backups.length);
        assertEquals(broken, Files.readString(backups[0].toPath()));
    }

    @Test
    void fileWithoutReadPermissionIsNeverReplaced() throws IOException {
        File file = new File(folder, "playerdata.yml");
        Files.writeString(file.toPath(), "players: {}\n");
        assumeTrue(file.setReadable(false) && !file.canRead(), "needs a file system with permissions, and not root");

        server.pvp.loadData();
        server.pvp.saveData();

        assertTrue(file.setReadable(true));
        assertEquals("players: {}\n", Files.readString(file.toPath()));
        assertTrue(server.log.stream().anyMatch(line -> line.contains("Could not save playerdata.yml")));
    }

    @Test
    void newPlayersFollowTheConfiguredDefaults() {
        server.config.set("default-pvp-state", true);
        server.config.set("scoreboard.default-on", false);
        PlayerData data = server.pvp.getPlayerData(UUID.randomUUID());
        assertTrue(data.isPvpEnabled());
        assertFalse(data.isScoreboardEnabled());
    }

    @Test
    void combatTagExpiresAndRoundsUp() {
        assertFalse(server.pvp.isInCombat(player));
        server.pvp.tagCombat(player);
        assertEquals(10, server.pvp.getCombatRemainingSeconds(player));
        now += 9_500;
        assertEquals(1, server.pvp.getCombatRemainingSeconds(player));
        now += 500;
        assertFalse(server.pvp.isInCombat(player));
    }

    @Test
    void pruningKeepsLiveTags() {
        server.pvp.tagCombat(player);
        now += 5_000;
        server.pvp.removeExpiredCombatTags();
        assertTrue(server.pvp.isInCombat(player));
    }

    @Test
    void turningTheTagOffFreesTaggedPlayers() {
        server.pvp.tagCombat(player);
        server.config.set("combat-tag.seconds", 0);
        server.pvp.loadConfigValues();
        assertFalse(server.pvp.isInCombat(player));
    }

    @Test
    void savesRequestedTogetherShareOneTask() {
        server.pvp.requestSave();
        server.pvp.requestSave();
        verify(server.scheduler, times(1)).runTaskLaterAsynchronously(any(), any(Runnable.class), anyLong());
        server.pvp.saveData();
        server.pvp.requestSave();
        verify(server.scheduler, times(2)).runTaskLaterAsynchronously(any(), any(Runnable.class), anyLong());
    }

    @Test
    void zoneAndDebtForcePvp() {
        assertFalse(server.pvp.isEffectivePvPEnabled(player));
        server.data(player).setPvpDebtSeconds(5);
        assertTrue(server.pvp.isForcedByDebt(player));
        assertTrue(server.pvp.isEffectivePvPEnabled(player));

        when(player.hasPermission("pvptoggle.bypass")).thenReturn(true);
        assertFalse(server.pvp.isEffectivePvPEnabled(player));

        server.createZone("arena", server.world);
        TestServer.place(player, server.world, 105, 64, 105);
        assertTrue(server.pvp.isForcedByZone(player)); // bypass is for playtime only
    }
}
