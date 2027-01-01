package org.SSoggy.SSoggyPvP.manager;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;

class ZoneTrackerTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Player");
    }

    @Test
    void exitCooldownsSuppressRepeatMessagesUntilForget() {
        server.set("zone-exit-cooldowns.chat", 3600, "zone-exit-cooldowns.actionbar", 3600);
        server.zone("arena", PvPZone.Type.PVP);

        TestServer.enterZone(player);
        server.seconds(1);
        player.readChat();
        player.moveTo(0, 64, 0);
        server.seconds(1);
        assertTrue(player.readChat().contains("You left the PvP zone."));
        assertNotNull(player.actionBar);

        TestServer.enterZone(player);
        server.seconds(1);
        player.readChat();
        player.actionBar = null;
        int sounds = player.sounds.size();
        player.moveTo(0, 64, 0);
        server.seconds(1);
        assertEquals("", player.readChat());
        assertNull(player.actionBar);
        assertTrue(player.sounds.size() > sounds);

        server.quit(player);
        player = server.join("Player");
        TestServer.enterZone(player);
        server.seconds(1);
        player.readChat();
        player.actionBar = null;
        player.moveTo(0, 64, 0);
        server.seconds(1);
        assertTrue(player.readChat().contains("You left the PvP zone."));
        assertNotNull(player.actionBar);
    }

    @Test
    void previewRequiresAValidSelectionAndEnabledConfig() {
        FakePlayer admin = server.joinAdmin("Admin");
        admin.holdsWand = true;
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        server.core.zones().select(admin.id(), 0, "world", 0, 64, 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        server.core.zones().select(admin.id(), 1, "nether", 1, 65, 1);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        server.core.zones().select(admin.id(), 1, "world", 1, 65, 1);
        admin.world = "nether";
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        admin.world = "world";
        admin.holdsWand = false;
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        admin.holdsWand = true;
        admin.permissions.remove(PvPCore.ADMIN_PERMISSION);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        admin.permissions.add(PvPCore.ADMIN_PERMISSION);
        server.set("zone-preview.enabled", false);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);

        server.set("zone-preview.enabled", true, "zone-preview.max-points-per-edge", 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(24, admin.particles);
    }
}
