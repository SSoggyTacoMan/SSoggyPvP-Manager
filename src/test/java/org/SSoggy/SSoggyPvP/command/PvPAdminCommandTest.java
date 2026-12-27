package org.SSoggy.SSoggyPvP.command;

import java.io.File;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PvPAdminCommandTest {

    @TempDir
    File folder;
    private TestServer server;
    private PvPAdminCommand command;
    private Player admin;
    private OfflinePlayer steve;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        command = new PvPAdminCommand(server.plugin);
        admin = server.join("Admin");
        when(admin.hasPermission("pvptoggle.admin")).thenReturn(true);
        steve = mock(OfflinePlayer.class);
        when(steve.getName()).thenReturn("Steve");
        when(steve.getUniqueId()).thenReturn(UUID.randomUUID());
        server.bukkit.when(Bukkit::getOfflinePlayers).thenReturn(new OfflinePlayer[]{steve});
        server.bukkit.when(() -> Bukkit.getPlayerExact("Admin")).thenReturn(admin);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void run(CommandSender sender, String line) {
        assertTrue(command.onCommand(sender, null, "pvpadmin", line.isEmpty() ? new String[0] : line.split(" ")));
    }

    private List<String> complete(CommandSender sender, String line) {
        return command.onTabComplete(sender, null, "pvpadmin", line.split(" ", -1));
    }

    private long steveDebt() {
        return server.pvp.getPlayerData(steve.getUniqueId()).getPvpDebtSeconds();
    }

    @Test
    void needsPermissionForCommandsAndCompletion() {
        Player nobody = server.join("Nobody");
        run(nobody, "reload");
        verify(nobody).sendMessage(contains("don't have permission"));
        verify(server.plugin, never()).reloadPluginConfig();
        assertEquals(List.of(), complete(nobody, ""));
        assertEquals(List.of(), complete(nobody, "player "));
    }

    @Test
    void zoneLifecycle() {
        run(admin, "zone create arena");
        verify(admin).sendMessage(contains("Select two corners"));

        server.zones.setPosition(admin.getUniqueId(), 0, new Location(server.world, 0, 0, 0));
        server.zones.setPosition(admin.getUniqueId(), 1, new Location(server.world, 9, 4, 1));
        run(admin, "zone create bad.name");
        verify(admin).sendMessage(contains("Invalid zone name"));
        run(admin, "zone create Arena");
        verify(admin).sendMessage(contains("(10 x 5 x 2 blocks)"));
        run(admin, "zone create arena");
        verify(admin).sendMessage(contains("already exists"));

        run(admin, "zone list");
        verify(admin).sendMessage(contains("PvP zones (1)"));
        run(admin, "zone info arena");
        verify(admin).sendMessage("§7To: §f9, 4, 1");
        assertEquals(List.of("Arena"), complete(admin, "zone delete a"));

        run(admin, "zone delete arena");
        run(admin, "zone delete arena");
        verify(admin).sendMessage(contains("Deleted zone"));
        verify(admin).sendMessage(contains("There is no zone"));
    }

    @Test
    void offlinePlayersCanBeManagedAndChangesAreSaved() {
        run(admin, "player steve setdebt 1h30m");
        assertEquals(5400, steveDebt());
        verify(admin).sendMessage(contains("Steve §ato §f1h 30m 0s"));
        verify(server.scheduler).runTaskLaterAsynchronously(any(), any(Runnable.class), anyLong());

        run(admin, "player Steve setdebt banana");
        run(admin, "player Steve setdebt");
        assertEquals(5400, steveDebt());
        verify(admin, times(2)).sendMessage(contains("Usage: /pvpadmin player <name> setdebt"));

        run(admin, "player Steve setpvp ON");
        assertTrue(server.pvp.getPlayerData(steve.getUniqueId()).isPvpEnabled());
        run(admin, "player Steve setpvp maybe");
        verify(admin).sendMessage(contains("setpvp <on|off>"));

        run(admin, "player Steve info");
        verify(admin).sendMessage("§7Forced PvP debt: §f1h 30m 0s");
        run(admin, "player Steve reset");
        assertEquals(0, steveDebt());

        run(admin, "player Ghost info");
        verify(admin).sendMessage(contains("never joined"));
    }

    @Test
    void warnsWhenDebtHasNoEffect() {
        when(admin.hasPermission("pvptoggle.bypass")).thenReturn(true);
        run(admin, "player Admin setdebt 20m");
        verify(admin).sendMessage(contains("no effect right now"));
    }

    @Test
    void incompleteCommandsShowUsage() {
        run(admin, "");
        verify(admin).sendMessage(contains("admin commands"));
        for (String line : new String[]{"zone", "zone create", "zone bogus x"}) run(admin, line);
        verify(admin, times(3)).sendMessage(contains("Usage: /pvpadmin zone"));
        for (String line : new String[]{"player", "player Steve", "player Steve bogus"}) run(admin, line);
        verify(admin, times(3)).sendMessage(contains("Usage: /pvpadmin player"));
    }

    @Test
    void consoleCannotUseTheWand() {
        CommandSender console = mock(CommandSender.class);
        when(console.hasPermission("pvptoggle.admin")).thenReturn(true);
        run(console, "wand");
        run(console, "zone create arena");
        verify(console, times(2)).sendMessage(contains("Only players"));
    }

    @Test
    void tabCompletion() {
        assertEquals(List.of("wand", "zone", "player", "reload"), complete(admin, ""));
        assertEquals(List.of("create", "delete", "list", "info"), complete(admin, "zone "));
        assertEquals(List.of("Admin"), complete(admin, "player a"));
        assertEquals(List.of("setdebt", "setpvp"), complete(admin, "player Admin set"));
        assertEquals(List.of("on", "off"), complete(admin, "player Admin setpvp "));
        assertEquals(List.of("20m"), complete(admin, "player Admin setdebt 2"));
        assertEquals(List.of(), complete(admin, "zone create "));
        assertEquals(List.of(), complete(admin, "reload "));
    }
}
