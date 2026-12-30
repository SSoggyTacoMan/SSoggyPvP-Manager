package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.model.PvPZone.Type;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;

class ZonesTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer admin;
    private Path file;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        admin = server.joinAdmin("Admin");
        file = folder.toPath().resolve("zones.yml");
    }

    private void select(int... corners) {
        admin.holdsWand = true;
        assertTrue(server.core.zoneTracker().onWandClick(admin, true, corners[0], corners[1], corners[2]));
        assertTrue(server.core.zoneTracker().onWandClick(admin, false, corners[3], corners[4], corners[5]));
    }

    @Test
    void zoneIncludesItsEdgesInItsOwnWorldOnly() {
        server.zone("Arena", Type.PVP);
        assertNotNull(server.core.zones().at("world", 100, 0, 100));
        assertNotNull(server.core.zones().at("world", 110, 255, 110));
        assertNull(server.core.zones().at("world", 111, 64, 105));
        assertNull(server.core.zones().at("nether", 105, 64, 105));
        assertEquals("Arena", server.core.zones().get("ARENA").name());
    }

    @Test
    void wandIsForAdminsHoldingIt() {
        FakePlayer nobody = server.join("Nobody");
        nobody.holdsWand = true;
        assertFalse(server.core.zoneTracker().onWandClick(nobody, true, 1, 2, 3));
        assertFalse(server.core.zoneTracker().onWandClick(admin, true, 1, 2, 3));
        select(1, 2, 3, 4, 5, 6);
        String chat = admin.readChat();
        assertTrue(chat.contains("Position 1 set to 1, 2, 3") && chat.contains("Position 2 set to 4, 5, 6"), chat);
    }

    @Test
    void creatingZones() {
        server.admin(admin, "zone create arena");
        assertTrue(admin.readChat().contains("Select two corners"));
        select(0, 60, 0, 9, 60, 1);
        server.admin(admin, "zone create bad.name");
        assertTrue(admin.readChat().contains("Invalid zone name"));
        server.admin(admin, "zone create arena huge");
        assertTrue(admin.readChat().contains("Usage"));
        server.admin(admin, "zone create Arena");
        String chat = admin.readChat();
        assertTrue(chat.contains("Created PvP zone 'Arena' (10 x 1 x 2 blocks)"), chat);
        assertTrue(chat.contains("only 1 block(s) high"), chat);
        assertNull(server.core.zones().selection(admin.id()));
        select(0, 60, 0, 9, 60, 1);
        server.admin(admin, "zone create arena");
        assertTrue(admin.readChat().contains("already exists"));
        server.admin(admin, "zone create spawn safe full-height");
        assertFalse(admin.readChat().contains("high"));
        PvPZone spawn = server.core.zones().get("spawn");
        assertEquals(Type.SAFE, spawn.type());
        assertTrue(spawn.contains("world", 5, -64, 1) && spawn.contains("world", 5, 319, 1));
    }

    @Test
    void cornersInDifferentWorldsAreRefused() {
        admin.holdsWand = true;
        server.core.zoneTracker().onWandClick(admin, true, 0, 0, 0);
        admin.world = "nether";
        server.core.zoneTracker().onWandClick(admin, false, 5, 5, 5);
        server.admin(admin, "zone create arena");
        assertTrue(admin.readChat().contains("in the same world"));
    }

    @Test
    void managingZones() {
        server.zone("Arena", Type.PVP);
        server.admin(admin, "zone type arena safe");
        assertEquals(Type.SAFE, server.core.zones().get("arena").type());
        server.admin(admin, "zone list");
        assertTrue(admin.readChat().contains("Arena (safe zone, world)"));
        server.admin(admin, "zone info arena");
        assertTrue(admin.readChat().contains("To: 110, 255, 110"));
        server.admin(admin, "zone delete ARENA");
        server.admin(admin, "zone delete arena");
        String chat = admin.readChat();
        assertTrue(chat.contains("Deleted zone 'Arena'") && chat.contains("There is no zone named 'arena'"), chat);
    }

    @Test
    void enteringAndLeavingIsAnnouncedOnce() {
        server.zone("arena", Type.PVP);
        TestServer.enterZone(admin);
        server.seconds(2);
        assertEquals("⚔ You entered a PvP zone.", admin.readChat());
        assertEquals("PvP zone|You can't turn PvP off here", admin.titles.get(0));
        assertEquals(BarColor.RED, admin.bars.get(Bar.ZONE).color());

        admin.moveTo(0, 64, 0);
        server.seconds(1);
        assertEquals("You left the PvP zone.", admin.readChat());
        assertFalse(admin.bars.containsKey(Bar.ZONE));
    }

    @Test
    void zoneChangesAroundAStandingPlayer() {
        TestServer.enterZone(admin);
        server.zone("arena", Type.PVP);
        server.seconds(1);
        assertTrue(admin.readChat().contains("entered a PvP zone"));
        server.zone("arena", Type.SAFE);
        server.seconds(1);
        assertTrue(admin.readChat().contains("entered a safe zone"));
        assertEquals(BarColor.GREEN, admin.bars.get(Bar.ZONE).color());
        server.set("zone-bossbar.enabled", false);
        server.seconds(1);
        assertFalse(admin.bars.containsKey(Bar.ZONE));
        server.core.zones().delete("arena");
        server.seconds(1);
        assertTrue(admin.readChat().contains("left the safe zone"));
    }

    @Test
    void outlineIsDrawnNearTheAdminOnly() {
        select(0, 64, 0, 1, 65, 1);
        server.ticks(10);
        assertEquals(36, admin.particles); // a 2x2x2 box: 12 edges, 3 points each
        admin.moveTo(5000, 64, 0);
        server.ticks(10);
        assertEquals(36, admin.particles);
    }

    @Test
    void zonesSurviveARestart() {
        server.zone("Arena", Type.SAFE);
        server.core.stop();
        PvPZone loaded = new TestServer(folder).core.zones().get("arena");
        assertEquals(new PvPZone("Arena", Type.SAFE, "world", 100, 0, 100, 110, 255, 110), loaded);
    }

    @Test
    void zonesFrom22HaveNoTypeAndArePvp() throws IOException {
        Files.writeString(file, "zones:\n  old:\n    name: Old\n    world: world\n    x1: 1\n    y1: 1\n    z1: 1\n    x2: 5\n    y2: 5\n    z2: 5\n");
        server.core.reload();
        assertEquals(Type.PVP, server.core.zones().get("old").type());
    }

    @Test
    void handEditsAreKeptAndAppliedOnReload() throws IOException {
        server.zone("arena", Type.PVP);
        Files.writeString(file, Files.readString(file).replace("x2: 110", "x2: 150"));
        server.core.zones().save();
        server.core.reload();
        assertEquals(150, server.core.zones().get("arena").x2());
        Files.writeString(file, "");
        server.core.reload();
        assertEquals(List.of(), server.core.zones().all());
    }

    @Test
    void unreadableFileKeepsTheCurrentZones() throws IOException {
        server.zone("arena", Type.PVP);
        Files.writeString(file, "zones:\n  \"unclosed: {{{\n");
        server.core.zones().load();
        assertNotNull(server.core.zones().get("arena"));
    }

    @Test
    void incompleteZoneIsSkippedInsteadOfLandingAtSpawn() throws IOException {
        Files.writeString(file, "zones:\n  broken:\n    world: world\n    x1: 5\n");
        server.core.reload();
        assertEquals(List.of(), server.core.zones().all());
        assertTrue(server.log.stream().anyMatch(line -> line.contains("'broken'")), server.log::toString);
    }

    @Test
    void quittingDropsTheSelection() {
        select(0, 0, 0, 5, 5, 5);
        server.quit(admin);
        assertNull(server.core.zones().selection(admin.id()));
    }

    @Test
    void zoneMatchesWorldCaseInsensitively() {
        server.core.zones().put(PvPZone.between("Arena", Type.PVP, "World", new int[]{0, 0, 0}, new int[]{10, 10, 10}));
        assertNotNull(server.core.zones().at("world", 5, 5, 5));
        assertNotNull(server.core.zones().at("WORLD", 5, 5, 5));
    }

    @Test
    void handEditedZoneKeyMismatchDoesNotDuplicateOnTypeChange() throws IOException {
        Files.writeString(file, "zones:\n  alias:\n    name: Arena\n    type: pvp\n    world: world\n"
                + "    x1: 1\n    y1: 1\n    z1: 1\n    x2: 5\n    y2: 5\n    z2: 5\n");
        server.core.reload();
        server.admin(admin, "zone type Arena safe");
        assertEquals(1, server.core.zones().all().size());
        assertEquals(Type.SAFE, server.core.zones().get("Arena").type());
    }

    @Test
    void failedPreReloadSaveKeepsInMemoryZones() throws IOException {
        Files.createDirectories(file); // a directory makes writing zones.yml fail cleanly everywhere
        server.zone("unsaved", Type.PVP);
        server.core.zones().load();
        assertNotNull(server.core.zones().get("unsaved"));
        Files.delete(file);
    }
}
