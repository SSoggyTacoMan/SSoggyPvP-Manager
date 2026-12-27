package org.SSoggy.SSoggyPvP.command;

import java.io.File;
import java.util.List;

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

class PvPCommandTest {

    @TempDir
    File folder;
    private TestServer server;
    private PvPCommand command;
    private Player player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        command = new PvPCommand(server.plugin);
        player = server.join("Steve");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void run(CommandSender sender, String... args) {
        assertTrue(command.onCommand(sender, null, "pvp", args));
    }

    private boolean isOn() {
        return server.data(player).isPvpEnabled();
    }

    @Test
    void onOffAndToggle() {
        run(player, "ON");
        assertTrue(isOn());
        run(player, "on");
        verify(player).sendMessage(contains("already §aon"));
        run(player, "off");
        assertFalse(isOn());
        run(player, "off");
        verify(player).sendMessage(contains("already §coff"));
        run(player, "toggle");
        assertTrue(isOn());
    }

    @Test
    void offIsBlockedByZoneDebtAndCombat() {
        run(player, "on");

        server.pvp.tagCombat(player);
        run(player, "off");
        verify(player).sendMessage(contains("in combat. Wait §f10s"));

        server.data(player).setPvpDebtSeconds(95);
        run(player, "off");
        verify(player).sendMessage(contains("another §f1m 35s"));

        server.createZone("arena", server.world);
        TestServer.place(player, server.world, 105, 64, 105);
        run(player, "off");
        verify(player).sendMessage(contains("inside a forced PvP zone"));

        assertTrue(isOn());
    }

    @Test
    void statusListsWhatApplies() {
        run(player);
        verify(player).sendMessage("§7PvP: §coff");
        verify(player).sendMessage("§7Next forced PvP: §f1h 0s");
        verify(player, never()).sendMessage(contains("Forced by"));

        server.data(player).setPvpDebtSeconds(60);
        run(player, "status");
        verify(player).sendMessage("§7PvP: §aon");
        verify(player).sendMessage("§7Forced by: §cplaytime debt");
        verify(player).sendMessage("§7Your toggle: §coff");
        verify(player).sendMessage("§7Time left: §f1m 0s");
    }

    @Test
    void statusLinesCanBeRemoved() {
        server.config.set("status.playtime", "");
        run(player, "status");
        verify(player, never()).sendMessage(contains("Playtime"));
    }

    @Test
    void sidebarToggle() {
        run(player, "board");
        verify(player).sendMessage(contains("disabled on this server"));
        when(server.scoreboards.isEnabled()).thenReturn(true);
        run(player, "board");
        assertFalse(server.data(player).isScoreboardEnabled());
        verify(server.scoreboards).updatePlayer(player);
    }

    @Test
    void consoleUnknownAndDisabledMenu() {
        CommandSender console = mock(CommandSender.class);
        run(console, "on");
        verify(console).sendMessage(contains("Only players"));
        run(player, "bogus");
        verify(player).sendMessage("§cUsage: /pvp <on|off|toggle|status|menu|board>");
        server.config.set("gui.enabled", false);
        run(player, "gui");
        verify(player).sendMessage(contains("menu is disabled"));
    }

    @Test
    void tabCompletion() {
        assertEquals(List.of("on", "off"), command.onTabComplete(player, null, "pvp", new String[]{"O"}));
        assertEquals(List.of(), command.onTabComplete(player, null, "pvp", new String[]{"on", ""}));
    }
}
