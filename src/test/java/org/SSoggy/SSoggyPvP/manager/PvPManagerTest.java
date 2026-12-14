package org.SSoggy.SSoggyPvP.manager;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.bukkit.configuration.file.FileConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PvPManagerTest {

    private PvPTogglePlugin plugin;
    private PvPManager pvpManager;
    private Logger logger;

    @TempDir
    File tempDir;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        logger = mock(Logger.class);
        FileConfiguration config = mock(FileConfiguration.class);

        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(logger);
        when(plugin.getDataFolder()).thenReturn(tempDir);

        pvpManager = new PvPManager(plugin);
    }

    @Test
    void testLoadDataInvalidUuid() throws IOException {
        File dataFile = new File(tempDir, "playerdata.yml");
        String yamlContent = "players:\n" +
                "  invalid-uuid-format:\n" +
                "    pvp-enabled: true\n" +
                "    total-playtime-seconds: 100\n" +
                "    processed-cycles: 1\n" +
                "    pvp-debt-seconds: 0\n" +
                "  " + UUID.randomUUID().toString() + ":\n" +
                "    pvp-enabled: false\n" +
                "    total-playtime-seconds: 50\n" +
                "    processed-cycles: 0\n" +
                "    pvp-debt-seconds: 10\n";
        Files.writeString(dataFile.toPath(), yamlContent);

        pvpManager.loadData();

        // Verify invalid UUID was skipped (1 valid UUID loaded)
        assertEquals(1, pvpManager.getAllPlayerData().size());

        // Verify logger was called for invalid UUID
        verify(logger).log(eq(java.util.logging.Level.WARNING),
                eq("Skipping invalid UUID in playerdata.yml: {0}"),
                eq("invalid-uuid-format"));
    }

    @Test
    void testCombatTagDisabledByDefault() {
        org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);

        pvpManager.tagCombat(player);

        assertFalse(pvpManager.isInCombat(player));
        assertEquals(0, pvpManager.getCombatRemainingSeconds(player));
    }

    @Test
    void testCombatTagActiveAndExpiry() {
        FileConfiguration config = plugin.getConfig();
        when(config.getLong("combat-tag.seconds", 10)).thenReturn(10L);
        pvpManager.loadConfigValues();

        org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);

        pvpManager.tagCombat(player);
        assertTrue(pvpManager.isInCombat(player));
        assertTrue(pvpManager.getCombatRemainingSeconds(player) > 0);

        // expired tag reads as not in combat
        pvpManager.tagCombatUntil(id, System.currentTimeMillis() - 1000);
        assertFalse(pvpManager.isInCombat(player));

        // quit clears the tag
        pvpManager.tagCombatUntil(id, System.currentTimeMillis() + 60_000);
        pvpManager.clearCombatTag(id);
        assertFalse(pvpManager.isInCombat(player));
    }

    @Test
    void testSaveLoadRoundTripPreservesAllPlayerFields() {
        UUID id = UUID.randomUUID();
        PlayerData data = pvpManager.getPlayerData(id);
        data.setPvpEnabled(true);
        data.setTotalPlaytimeSeconds(4321);
        data.setProcessedCycles(3);
        data.setPvpDebtSeconds(789);
        data.setScoreboardEnabled(true);

        pvpManager.saveData();

        PvPManager loaded = new PvPManager(plugin);
        loaded.loadData();
        PlayerData roundTripped = loaded.getAllPlayerData().get(id);
        assertNotNull(roundTripped);
        assertTrue(roundTripped.isPvpEnabled());
        assertEquals(4321, roundTripped.getTotalPlaytimeSeconds());
        assertEquals(3, roundTripped.getProcessedCycles());
        assertEquals(789, roundTripped.getPvpDebtSeconds());
        assertTrue(roundTripped.isScoreboardEnabled());
    }

    @Test
    void testCorruptedPlayerDataFileDoesNotCrashOrOverwrite() throws IOException {
        File dataFile = new File(tempDir, "playerdata.yml");
        String broken = "players:\n  bad: [unclosed\n";
        Files.writeString(dataFile.toPath(), broken);

        PvPManager loaded = new PvPManager(plugin);
        assertDoesNotThrow(loaded::loadData);
        assertEquals(0, loaded.getAllPlayerData().size());
        assertEquals(broken, Files.readString(dataFile.toPath()), "corrupt file must be left untouched");
        verify(logger).log(eq(java.util.logging.Level.WARNING),
                eq("Failed to load {0}: {1}; file left untouched"), any(Object[].class));
    }
}
