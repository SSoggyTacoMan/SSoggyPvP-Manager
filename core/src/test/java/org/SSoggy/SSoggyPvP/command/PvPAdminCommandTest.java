package org.SSoggy.SSoggyPvP.command;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;

class PvPAdminCommandTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer admin;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        admin = server.joinAdmin("Admin");
    }

    @Test
    void helpAndWandFailuresAreReported() {
        server.admin(admin, "bogus");
        String help = admin.readChat();
        assertTrue(help.contains("SSoggyPvP admin commands"), help);
        assertTrue(help.contains("/pvpadmin reload"), help);

        admin.inventoryFull = true;
        server.admin(admin, "wand");
        assertTrue(admin.readChat().contains("Your inventory is full."));
    }

    @Test
    void consoleCannotCreateAZone() {
        server.admin(server.console(), "zone create arena");
        assertEquals(List.of("Only players can use this command."), server.consoleOutput);
    }

    @Test
    void zoneOptionsAndUsageAreChecked() {
        server.admin(admin, "zone list");
        assertTrue(admin.readChat().contains("There are no zones yet."));

        server.zone("arena", PvPZone.Type.PVP);
        server.admin(admin, "zone type arena");
        assertTrue(admin.readChat().contains("Usage: /pvpadmin zone type <name> <pvp|safe>"));

        admin.holdsWand = true;
        assertTrue(server.core.zoneTracker().onWandClick(admin, true, 0, 60, 0));
        assertTrue(server.core.zoneTracker().onWandClick(admin, false, 9, 60, 1));
        server.admin(admin, "zone create explicit pvp");
        assertEquals(PvPZone.Type.PVP, server.core.zones().get("explicit").type());
    }

    @Test
    void playerEventAndLogUsageAreChecked() {
        server.join("Bob");
        server.admin(admin, "player Bob setpvp maybe");
        assertTrue(admin.readChat().contains("Usage: /pvpadmin player <name> setpvp <on|off>"));

        server.admin(admin, "event stop");
        assertTrue(admin.readChat().contains("no PvP event or truce"));

        server.admin(admin, "log 0");
        assertTrue(admin.readChat().contains("Usage: /pvpadmin log [lines]"));
    }

    @Test
    void oversizedLogCountFallsBackToTheMaximum() {
        server.admin(admin, "event truce 5m");
        admin.readChat();
        server.admin(admin, "log 999999999999999999999");
        String chat = admin.readChat();
        assertTrue(chat.contains("Admin: event truce 5m"), chat);
        assertFalse(chat.contains("Usage:"), chat);
    }

    @Test
    void completionStopsAfterTheLastArgument() {
        server.join("Bob");
        assertEquals(List.of("create", "delete", "type", "list", "info"),
                server.core.adminCommand().complete(admin, new String[]{"zone", ""}));
        assertEquals(List.of("info", "reset", "setdebt", "setpvp"),
                server.core.adminCommand().complete(admin, new String[]{"player", "Bob", ""}));
        assertEquals(List.of(), server.core.adminCommand().complete(admin,
                new String[]{"zone", "create", "arena", "bogus", ""}));
        assertEquals(List.of(), server.core.adminCommand().complete(admin,
                new String[]{"zone", "create", "arena", "pvp", "full-height", ""}));
        assertEquals(List.of(), server.core.adminCommand().complete(admin,
                new String[]{"player", "Bob", "info", "extra", ""}));
        assertEquals(List.of(), server.core.adminCommand().complete(admin,
                new String[]{"event", "pvp", "10m", ""}));
    }

    @Test
    void invalidPlayerChangesLeaveDataAndLogUntouched() {
        FakePlayer bob = server.join("Bob");
        server.data(bob).setPvpEnabled(true);
        server.data(bob).setPvpDebtSeconds(40);

        server.admin(admin, "player Bob setdebt nope");
        server.admin(admin, "player Bob setpvp maybe");

        assertTrue(server.data(bob).isPvpEnabled());
        assertEquals(40, server.data(bob).getPvpDebtSeconds());
        assertEquals(List.of(), server.core.adminLog().last(10));
        String chat = admin.readChat();
        assertTrue(chat.contains("setdebt <duration>"), chat);
        assertTrue(chat.contains("setpvp <on|off>"), chat);
    }

    @Test
    void logDefaultsToTheTenNewestEntries() {
        for (int i = 0; i < 12; i++) server.core.adminLog().add("Admin", "change" + i);

        server.admin(admin, "log");

        assertEquals(10, admin.chat.size());
        assertTrue(admin.chat.get(0).contains("Admin: change2"));
        assertTrue(admin.chat.get(9).contains("Admin: change11"));
    }
}
