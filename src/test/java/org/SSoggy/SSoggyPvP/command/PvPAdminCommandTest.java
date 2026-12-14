package org.SSoggy.SSoggyPvP.command;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PvPAdminCommandTest {

    private PvPTogglePlugin plugin;
    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private FileConfiguration config;
    private PvPAdminCommand command;
    private CommandSender sender;
    private MockedStatic<Bukkit> mockedBukkit;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        pvpManager = mock(PvPManager.class);
        zoneManager = mock(ZoneManager.class);
        config = mock(FileConfiguration.class);

        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getConfig()).thenReturn(config);

        sender = mock(CommandSender.class);
        when(sender.hasPermission("pvptoggle.admin")).thenReturn(true);

        command = new PvPAdminCommand(plugin);
        mockedBukkit = mockStatic(Bukkit.class);
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
    }

    @Test
    void testNoPermission() {
        when(sender.hasPermission("pvptoggle.admin")).thenReturn(false);

        boolean result = command.onCommand(sender, null, "pvpadmin", new String[]{"reload"});

        assertTrue(result);
        verify(sender).sendMessage(contains("don't have permission"));
        verify(plugin, never()).reloadPluginConfigAsync(any());
    }

    @Test
    void testNoArgsShowsHelp() {
        command.onCommand(sender, null, "pvpadmin", new String[0]);
        verify(sender, atLeastOnce()).sendMessage(contains("pvpadmin"));
    }

    @Test
    void testUnknownSubcommandShowsHelp() {
        command.onCommand(sender, null, "pvpadmin", new String[]{"bogus"});
        verify(sender, atLeastOnce()).sendMessage(contains("pvpadmin"));
    }

    @Test
    void testZoneCreateInvalidName() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.hasPermission("pvptoggle.admin")).thenReturn(true);
        when(player.spigot()).thenReturn(mock(Player.Spigot.class));

        command.onCommand(player, null, "pvpadmin", new String[]{"zone", "create", "bad.name!"});

        verify(player).sendMessage(contains("Invalid zone name"));
        verify(zoneManager, never()).createZone(anyString(), any());
    }

    @Test
    void testZoneCreateSuccess() {
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.hasPermission("pvptoggle.admin")).thenReturn(true);
        when(player.spigot()).thenReturn(mock(Player.Spigot.class));
        when(zoneManager.createZone("arena", id)).thenReturn(true);
        when(zoneManager.getZone("arena")).thenReturn(null,
                new PvPZone("arena", "world", new PvPZone.Corners(0, 0, 0, 9, 9, 9)));

        command.onCommand(player, null, "pvpadmin", new String[]{"zone", "create", "arena"});

        verify(player).sendMessage(contains("created successfully"));
        verify(player).sendMessage(contains("10 × 10 × 10"));
    }

    @Test
    void testZoneDeleteNotFound() {
        when(zoneManager.deleteZone("nope")).thenReturn(false);

        command.onCommand(sender, null, "pvpadmin", new String[]{"zone", "delete", "nope"});

        verify(sender).sendMessage(contains("not found"));
    }

    @Test
    void testZoneListEmpty() {
        when(zoneManager.getZones()).thenReturn(List.of());

        command.onCommand(sender, null, "pvpadmin", new String[]{"zone", "list"});

        verify(sender).sendMessage(contains("No PvP zones"));
    }

    @Test
    void testSetDebtParsesDuration() {
        OfflinePlayer target = mock(OfflinePlayer.class);
        UUID id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
        when(target.getName()).thenReturn("Steve");
        PlayerData data = new PlayerData();
        mockedBukkit.when(() -> Bukkit.getPlayerExact(anyString())).thenReturn(null);
        mockedBukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[]{target});
        when(pvpManager.getPlayerData(id)).thenReturn(data);

        command.onCommand(sender, null, "pvpadmin", new String[]{"player", "Steve", "setdebt", "1h30m"});

        assertEquals(5400, data.getPvpDebtSeconds());
        verify(sender).sendMessage(contains("set to"));
    }

    @Test
    void testSetDebtRejectsGarbage() {
        OfflinePlayer target = mock(OfflinePlayer.class);
        UUID id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
        when(target.getName()).thenReturn("Steve");
        PlayerData data = new PlayerData();
        mockedBukkit.when(() -> Bukkit.getPlayerExact(anyString())).thenReturn(null);
        mockedBukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[]{target});
        when(pvpManager.getPlayerData(id)).thenReturn(data);

        command.onCommand(sender, null, "pvpadmin", new String[]{"player", "Steve", "setdebt", "banana"});

        assertEquals(0, data.getPvpDebtSeconds());
        verify(sender).sendMessage(contains("Invalid duration"));
    }

    @Test
    void testSetPvp() {
        OfflinePlayer target = mock(OfflinePlayer.class);
        UUID id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
        when(target.getName()).thenReturn("Steve");
        PlayerData data = new PlayerData();
        data.setPvpEnabled(false);
        mockedBukkit.when(() -> Bukkit.getPlayerExact(anyString())).thenReturn(null);
        mockedBukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[]{target});
        when(pvpManager.getPlayerData(id)).thenReturn(data);

        command.onCommand(sender, null, "pvpadmin", new String[]{"player", "Steve", "setpvp", "on"});

        assertTrue(data.isPvpEnabled());
        verify(sender).sendMessage(contains("set to"));
    }

    @Test
    void testSetPvpRejectsBadValue() {
        OfflinePlayer target = mock(OfflinePlayer.class);
        UUID id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
        when(target.getName()).thenReturn("Steve");
        PlayerData data = new PlayerData();
        mockedBukkit.when(() -> Bukkit.getPlayerExact(anyString())).thenReturn(null);
        mockedBukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[]{target});
        when(pvpManager.getPlayerData(id)).thenReturn(data);

        command.onCommand(sender, null, "pvpadmin", new String[]{"player", "Steve", "setpvp", "maybe"});

        assertFalse(data.isPvpEnabled());
        verify(sender).sendMessage(contains("Usage"));
    }

    @Test
    void testPlayerNotFound() {
        mockedBukkit.when(() -> Bukkit.getPlayerExact(anyString())).thenReturn(null);
        mockedBukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[0]);

        command.onCommand(sender, null, "pvpadmin", new String[]{"player", "Ghost", "info"});

        verify(sender).sendMessage(contains("has never joined"));
    }

    @Test
    void testReloadStartsAsyncAndReportsStartedThenSuccess() {
        @SuppressWarnings("unchecked")
        Consumer<Boolean>[] callback = new Consumer[1];
        when(plugin.reloadPluginConfigAsync(any())).thenAnswer(invocation -> {
            callback[0] = invocation.getArgument(0);
            return true;
        });

        command.onCommand(sender, null, "pvpadmin", new String[]{"reload"});

        verify(plugin).reloadPluginConfigAsync(any());
        verify(sender).sendMessage(contains("Reloading configuration"));
        verify(sender, never()).sendMessage(contains("reloaded!"));
        assertNotNull(callback[0]);
        callback[0].accept(true);
        verify(sender).sendMessage(contains("Configuration reloaded!"));
    }

    @Test
    void testReloadFailureAndBusyMessages() {
        @SuppressWarnings("unchecked")
        Consumer<Boolean>[] callback = new Consumer[1];
        when(plugin.reloadPluginConfigAsync(any())).thenAnswer(invocation -> {
            callback[0] = invocation.getArgument(0);
            return true;
        });
        command.onCommand(sender, null, "pvpadmin", new String[]{"reload"});
        callback[0].accept(false);
        verify(sender).sendMessage(contains("reload failed"));

        when(plugin.reloadPluginConfigAsync(any())).thenReturn(false);
        command.onCommand(sender, null, "pvpadmin", new String[]{"reload"});
        verify(sender).sendMessage(contains("already in progress"));
    }

    @Test
    void testTabCompleteEmptyWithoutPermission() {
        when(sender.hasPermission("pvptoggle.admin")).thenReturn(false);
        assertTrue(command.onTabComplete(sender, null, "pvpadmin", new String[]{""}).isEmpty());
        assertTrue(command.onTabComplete(sender, null, "pvpadmin", new String[0]).isEmpty());
    }

    @Test
    void testTabCompleteEmptyArgsDoesNotThrow() {
        assertNotNull(command.onTabComplete(sender, null, "pvpadmin", new String[0]));
    }

    @Test
    void testTabCompleteFirstArg() {
        List<String> result = command.onTabComplete(sender, null, "pvpadmin", new String[]{""});
        assertTrue(result.containsAll(List.of("wand", "zone", "player", "reload")));
        assertFalse(result.contains("simtime"));
    }
}
