package org.SSoggy.SSoggyPvP.command;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PvPCommandTest {

    private PvPTogglePlugin plugin;
    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private PlaytimeManager playtimeManager;
    private PvPCommand command;
    private Player player;
    private PlayerData data;
    private final UUID playerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        pvpManager = mock(PvPManager.class);
        zoneManager = mock(ZoneManager.class);
        playtimeManager = mock(PlaytimeManager.class);
        FileConfiguration config = mock(FileConfiguration.class);

        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getPlaytimeManager()).thenReturn(playtimeManager);
        when(plugin.getConfig()).thenReturn(config);

        player = mock(Player.class);
        data = new PlayerData();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(mock(Location.class));
        when(player.spigot()).thenReturn(mock(Player.Spigot.class));
        when(player.hasPermission("pvptoggle.use")).thenReturn(true);
        when(pvpManager.getPlayerData(playerId)).thenReturn(data);

        command = new PvPCommand(plugin);
    }

    @Test
    void testPlayerWithoutPermissionIsDenied() {
        when(player.hasPermission("pvptoggle.use")).thenReturn(false);
        data.setPvpEnabled(false);

        command.onCommand(player, null, "pvp", new String[]{"on"});

        assertFalse(data.isPvpEnabled());
        verify(player).sendMessage(contains("don't have permission"));
        assertTrue(command.onTabComplete(player, null, "pvp", new String[]{""}).isEmpty());
    }

    @Test
    void testConsoleGetsCleanMessage() {
        CommandSender console = mock(CommandSender.class);

        boolean result = command.onCommand(console, null, "pvp", new String[]{"on"});

        assertTrue(result); // no double usage print
        verify(console).sendMessage(contains("only be used by players"));
    }

    @Test
    void testUnknownSubcommandShowsUsage() {
        boolean result = command.onCommand(player, null, "pvp", new String[]{"xyz"});

        assertTrue(result);
        verify(player).sendMessage(contains("Usage: /pvp"));
    }

    @Test
    void testToggleTurnsOn() {
        data.setPvpEnabled(false);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);

        command.onCommand(player, null, "pvp", new String[]{"toggle"});

        assertTrue(data.isPvpEnabled());
        verify(player).sendMessage(contains("PvP has been enabled"));
    }

    @Test
    void testToggleTurnsOff() {
        data.setPvpEnabled(true);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);

        command.onCommand(player, null, "pvp", new String[]{"toggle"});

        assertFalse(data.isPvpEnabled());
        verify(player).sendMessage(contains("PvP has been disabled"));
    }

    @Test
    void testToggleOffBlockedInZone() {
        data.setPvpEnabled(true);
        when(pvpManager.isForcedPvP(player)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(player.getLocation())).thenReturn(true);

        command.onCommand(player, null, "pvp", new String[]{"off"});

        assertTrue(data.isPvpEnabled()); // unchanged
        verify(player).sendMessage(contains("forced PvP zone"));
    }

    @Test
    void testToggleOffBlockedByDebtShowsTime() {
        data.setPvpEnabled(true);
        data.setPvpDebtSeconds(95);
        when(pvpManager.isForcedPvP(player)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(player.getLocation())).thenReturn(false);

        command.onCommand(player, null, "pvp", new String[]{"off"});

        assertTrue(data.isPvpEnabled());
        verify(player).sendMessage(contains("1m 35s")); // %time% placeholder filled
    }

    @Test
    void testToggleOffBlockedByCombatTag() {
        data.setPvpEnabled(true);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);
        when(pvpManager.isInCombat(player)).thenReturn(true);
        when(pvpManager.getCombatRemainingSeconds(player)).thenReturn(7L);

        command.onCommand(player, null, "pvp", new String[]{"off"});

        assertTrue(data.isPvpEnabled()); // unchanged
        verify(player).sendMessage(contains("in combat"));
        verify(player).sendMessage(contains("7s"));
    }

    @Test
    void testStatusShowsNextCycleCountdown() {
        when(pvpManager.isEffectivePvPEnabled(player)).thenReturn(false);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(false);
        when(playtimeManager.getCycleSeconds()).thenReturn(3600L);
        data.setTotalPlaytimeSeconds(100);

        command.onCommand(player, null, "pvp", new String[]{"status"});

        verify(player).sendMessage(contains("Next forced PvP in"));
        verify(player).sendMessage(contains("58m 20s"));
    }

    @Test
    void testStatusCountdownUsesNextMilestoneAfterCycleChange() {
        // 3h30m played, 3 processed cycles under an old 60m cycle; cycle changed to 120m.
        // Countdown must be (3+1)*120m - 3h30m = 4h30m, not 120m - (3h30m % 120m) = 30m.
        when(pvpManager.isEffectivePvPEnabled(player)).thenReturn(false);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(false);
        when(playtimeManager.getCycleSeconds()).thenReturn(7200L);
        data.setTotalPlaytimeSeconds(12600);
        data.setProcessedCycles(3);

        command.onCommand(player, null, "pvp", new String[]{"status"});

        verify(player).sendMessage(contains("4h 30m 0s"));
        // the old (wrong) modulo-based value would have been just "30m 0s"
        verify(player, never()).sendMessage(contains("§f30m 0s"));
    }

    @Test
    void testMenuSubcommandOpensGui() {
        FileConfiguration config = plugin.getConfig();
        when(config.getBoolean("gui.enabled", true)).thenReturn(true);

        try (org.mockito.MockedStatic<org.SSoggy.SSoggyPvP.gui.PvPMenu> mockedMenu = mockStatic(org.SSoggy.SSoggyPvP.gui.PvPMenu.class)) {
            command.onCommand(player, null, "pvp", new String[]{"menu"});
            mockedMenu.verify(() -> org.SSoggy.SSoggyPvP.gui.PvPMenu.open(plugin, player));
        }
    }

    @Test
    void testMenuDisabledShowsMessage() {
        FileConfiguration config = plugin.getConfig();
        when(config.getBoolean("gui.enabled", true)).thenReturn(false);

        try (org.mockito.MockedStatic<org.SSoggy.SSoggyPvP.gui.PvPMenu> mockedMenu = mockStatic(org.SSoggy.SSoggyPvP.gui.PvPMenu.class)) {
            command.onCommand(player, null, "pvp", new String[]{"gui"});
            mockedMenu.verify(() -> org.SSoggy.SSoggyPvP.gui.PvPMenu.open(any(), any()), never());
        }
        verify(player).sendMessage(contains("menu is disabled"));
    }

    @Test
    void testBoardToggleFlipsAndUpdates() {
        org.SSoggy.SSoggyPvP.manager.ScoreboardManager scoreboardManager =
                mock(org.SSoggy.SSoggyPvP.manager.ScoreboardManager.class);
        when(plugin.getScoreboardManager()).thenReturn(scoreboardManager);
        assertTrue(data.isScoreboardEnabled()); // default

        command.onCommand(player, null, "pvp", new String[]{"board"});

        assertFalse(data.isScoreboardEnabled());
        verify(scoreboardManager).updatePlayer(player);
        verify(player).sendMessage(contains("disabled"));
    }

    @Test
    void testTabComplete() {
        assertEquals(java.util.List.of("on", "off", "toggle", "status", "menu", "board"),
                command.onTabComplete(player, null, "pvp", new String[]{""}));
        assertEquals(java.util.List.of("on", "off"),
                command.onTabComplete(player, null, "pvp", new String[]{"o"}));
        assertEquals(java.util.List.of("menu"),
                command.onTabComplete(player, null, "pvp", new String[]{"m"}));
        assertTrue(command.onTabComplete(player, null, "pvp", new String[]{"on", "x"}).isEmpty());
    }
}
