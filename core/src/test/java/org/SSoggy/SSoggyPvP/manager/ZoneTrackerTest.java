package org.SSoggy.SSoggyPvP.manager;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;

/** Zone enter/leave announcements, the zone boss bar, and the wand selection preview. */
class ZoneTrackerTest {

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
    void enteringAndLeavingAPvpZoneIsAnnounced() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(admin);
        server.ticks(5); // the tracker runs every 5 ticks

        String chat = admin.readChat();
        assertTrue(chat.contains("You entered a PvP zone."), chat);
        assertEquals("PvP zone", admin.actionBar);
        assertTrue(admin.sounds.contains("ENTITY_ENDER_DRAGON_GROWL"));
        assertEquals("PvP zone|You can't turn PvP off here", admin.titles.get(0));
        assertEquals("PvP zone", admin.bars.get(Bar.ZONE).title());
        assertEquals(BarColor.RED, admin.bars.get(Bar.ZONE).color());
        assertEquals(1f, admin.bars.get(Bar.ZONE).progress(), 0.001f);

        admin.moveTo(0, 64, 0);
        server.ticks(5);
        assertTrue(admin.readChat().contains("You left the PvP zone."));
        assertEquals("You left the PvP zone", admin.actionBar);
        assertTrue(admin.sounds.contains("ENTITY_PLAYER_LEVELUP"));
        assertFalse(admin.bars.containsKey(Bar.ZONE));
    }

    @Test
    void safeZonesHaveTheirOwnWordsAndAGreenBar() {
        server.zone("spawn", PvPZone.Type.SAFE);
        TestServer.enterZone(admin);
        server.ticks(5);
        assertTrue(admin.readChat().contains("You entered a safe zone."));
        assertEquals("Safe zone", admin.bars.get(Bar.ZONE).title());
        assertEquals(BarColor.GREEN, admin.bars.get(Bar.ZONE).color());

        admin.moveTo(0, 64, 0);
        server.ticks(5);
        assertTrue(admin.readChat().contains("You left the safe zone."));
        assertFalse(admin.bars.containsKey(Bar.ZONE));
    }

    @Test
    void exitChatIsThrottledButTheActionbarIsNot() {
        server.set("zone-exit-cooldowns.chat", 3600);
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(admin);
        server.ticks(5);
        admin.moveTo(0, 64, 0);
        server.ticks(5);
        assertTrue(admin.readChat().contains("You left the PvP zone.")); // first exit: sent

        TestServer.enterZone(admin);
        server.ticks(5);
        admin.readChat();
        admin.moveTo(0, 64, 0);
        server.ticks(5);
        // within the one-hour chat cooldown: no second chat message, but the actionbar (cooldown 0) shows
        assertFalse(admin.readChat().contains("You left the PvP zone."));
        assertEquals("You left the PvP zone", admin.actionBar);

        server.set("zone-exit-cooldowns.chat", 0); // 0 = always
        TestServer.enterZone(admin);
        server.ticks(5);
        admin.moveTo(0, 64, 0);
        server.ticks(5);
        assertTrue(admin.readChat().contains("You left the PvP zone."));
    }

    @Test
    void changingTheZoneTypeUnderAStandingPlayerReannounces() {
        TestServer.enterZone(admin);
        server.zone("arena", PvPZone.Type.PVP);
        server.ticks(5);
        assertTrue(admin.readChat().contains("entered a PvP zone"));

        server.zone("arena", PvPZone.Type.SAFE);
        server.ticks(5);
        assertTrue(admin.readChat().contains("entered a safe zone"));
        assertEquals(BarColor.GREEN, admin.bars.get(Bar.ZONE).color());

        server.core.zones().delete("arena");
        server.ticks(5);
        assertTrue(admin.readChat().contains("left the safe zone"));
        assertFalse(admin.bars.containsKey(Bar.ZONE));
    }

    @Test
    void theBossbarCanBeTurnedOffButTheChatStays() {
        server.set("zone-bossbar.enabled", false);
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(admin);
        server.ticks(5);
        assertTrue(admin.readChat().contains("entered a PvP zone"));
        assertFalse(admin.bars.containsKey(Bar.ZONE));
    }

    @Test
    void quittingForgetsTheZoneSoARejoinAnnouncesAgain() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(admin);
        server.ticks(5);
        admin.readChat();
        server.quit(admin);

        admin = server.joinAdmin("Admin"); // same name, same id
        TestServer.enterZone(admin);
        server.ticks(5);
        assertTrue(admin.readChat().contains("entered a PvP zone"));
    }

    @Test
    void wandClicksNeedTheWandAndAdminAndStoreBothCorners() {
        FakePlayer nobody = server.join("Nobody");
        nobody.holdsWand = true;
        assertFalse(server.core.zoneTracker().onWandClick(nobody, true, 1, 2, 3)); // not an admin
        assertFalse(server.core.zoneTracker().onWandClick(admin, true, 1, 2, 3)); // not holding the wand
        assertNull(server.core.zones().selection(admin.id()));

        admin.holdsWand = true;
        assertTrue(server.core.zoneTracker().onWandClick(admin, true, 1, 2, 3));
        assertTrue(server.core.zoneTracker().onWandClick(admin, false, 4, 5, 6));
        ZoneManager.Selection selection = server.core.zones().selection(admin.id());
        assertNotNull(selection);
        assertTrue(selection.isComplete());
        assertEquals("world", selection.world());
        assertArrayEquals(new int[]{1, 2, 3}, selection.corner(0));
        assertArrayEquals(new int[]{4, 5, 6}, selection.corner(1));
        String chat = admin.readChat();
        assertTrue(chat.contains("Position 1 set to 1, 2, 3") && chat.contains("Position 2 set to 4, 5, 6"), chat);
    }

    @Test
    void previewIsDrawnOnlyForACompleteSelectionNearTheWandHolder() {
        FakePlayer nobody = server.join("Nobody");
        admin.holdsWand = true;
        server.core.zoneTracker().onWandClick(admin, true, 0, 64, 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles); // only one corner picked

        server.core.zoneTracker().onWandClick(admin, false, 60, 64, 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(100, admin.particles); // 4 x-edges x 21 points + 4+4 short edges x 2 points
        assertEquals(0, nobody.particles); // selections belong to the player who clicked

        admin.moveTo(5000, 64, 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(100, admin.particles); // beyond the 96-block preview distance

        admin.moveTo(0, 64, 0);
        admin.holdsWand = false;
        server.core.zoneTracker().drawSelections();
        assertEquals(100, admin.particles); // without the wand there is nothing to draw

        admin.holdsWand = true;
        admin.world = "nether";
        server.core.zoneTracker().drawSelections();
        assertEquals(100, admin.particles); // the selection is in another world
    }

    @Test
    void previewPointsPerEdgeAreClampedBetweenOneAndFifty() {
        admin.holdsWand = true;
        server.core.zoneTracker().onWandClick(admin, true, 0, 64, 0);
        server.core.zoneTracker().onWandClick(admin, false, 60, 64, 0);

        server.core.zoneTracker().drawSelections();
        assertEquals(100, admin.particles); // default: 20 points per edge

        server.set("zone-preview.max-points-per-edge", 100); // clamped to 50
        admin.particles = 0;
        server.core.zoneTracker().drawSelections();
        assertEquals(220, admin.particles); // 4 x 51 + 16

        server.set("zone-preview.max-points-per-edge", 0); // clamped to 1
        admin.particles = 0;
        server.core.zoneTracker().drawSelections();
        assertEquals(24, admin.particles); // 4 x 2 + 16
    }

    @Test
    void thePreviewCanBeTurnedOff() {
        server.set("zone-preview.enabled", false);
        admin.holdsWand = true;
        server.core.zoneTracker().onWandClick(admin, true, 0, 64, 0);
        server.core.zoneTracker().onWandClick(admin, false, 60, 64, 0);
        server.core.zoneTracker().drawSelections();
        assertEquals(0, admin.particles);
    }
}
