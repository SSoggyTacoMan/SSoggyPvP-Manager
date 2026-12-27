package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;

class ZoneManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private ZoneManager zones;
    private Path file;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        zones = server.zones;
        file = folder.toPath().resolve("zones.yml");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private Location at(int x, int y, int z) {
        return new Location(server.world, x, y, z);
    }

    @Test
    void zoneIncludesItsEdgesInItsOwnWorldOnly() {
        server.createZone("Arena", server.world);
        assertTrue(zones.isInForcedPvPZone(at(100, 0, 100)));
        assertTrue(zones.isInForcedPvPZone(at(110, 255, 110)));
        assertFalse(zones.isInForcedPvPZone(at(111, 64, 105)));
        assertFalse(zones.isInForcedPvPZone(new Location(TestServer.world("nether"), 105, 64, 105)));
        assertFalse(zones.isInForcedPvPZone(new Location(null, 105, 64, 105)));
        assertEquals("Arena", zones.getZone("ARENA").getName());
        assertEquals(List.of("Arena"), zones.getZoneNames());
    }

    @Test
    void creatingNeedsAValidNameAndACompleteSelectionInOneWorld() {
        UUID admin = UUID.randomUUID();
        assertFalse(zones.createZone("arena", admin));
        zones.setPosition(admin, 0, at(0, 0, 0));
        assertFalse(zones.createZone("arena", admin));
        zones.setPosition(admin, 1, new Location(TestServer.world("nether"), 5, 5, 5));
        assertFalse(zones.createZone("arena", admin));
        zones.setPosition(admin, 1, at(5, 5, 5));
        for (String bad : new String[]{"", "a.b", "has space", "../escape", "x".repeat(33)}) {
            assertFalse(zones.createZone(bad, admin), bad);
        }
        assertTrue(zones.createZone("arena", admin));
        assertNull(zones.getSelection(admin));
    }

    @Test
    void zonesSurviveARestart() {
        server.createZone("Arena", server.world);
        zones.saveZones();

        ZoneManager restarted = new ZoneManager(server.plugin);
        restarted.loadZones();
        assertEquals("Arena", restarted.getZoneAt(at(105, 64, 105)).getName());
    }

    @Test
    void reloadDoesNotDropAZoneThatIsStillWaitingToBeSaved() {
        server.createZone("arena", server.world); // the async save has not run
        zones.loadZones();
        assertNotNull(zones.getZone("arena"));
    }

    @Test
    void autosaveDoesNotOverwriteHandEdits() throws IOException {
        server.createZone("arena", server.world);
        zones.saveZones();
        Files.writeString(file, Files.readString(file).replace("x2: 110", "x2: 150"));

        zones.saveZones();
        zones.loadZones();

        assertEquals(150, zones.getZone("arena").getX2());
    }

    @Test
    void removingEveryZoneByHandAppliesOnReload() throws IOException {
        server.createZone("arena", server.world);
        zones.saveZones();
        Files.writeString(file, "");
        zones.loadZones();
        assertTrue(zones.getZones().isEmpty());
    }

    @Test
    void unreadableFileKeepsTheCurrentZones() throws IOException {
        server.createZone("arena", server.world);
        zones.saveZones();
        Files.writeString(file, "zones:\n  \"unclosed: {{{\n");
        zones.loadZones();
        assertNotNull(zones.getZone("arena"));
    }

    @Test
    void incompleteZoneIsSkippedInsteadOfLandingAtSpawn() throws IOException {
        Files.writeString(file, "zones:\n  broken:\n    world: world\n    x1: 5\n");
        zones.loadZones();
        assertTrue(zones.getZones().isEmpty());
        assertTrue(server.log.stream().anyMatch(line -> line.contains("'broken'")), server.log::toString);
    }

    @Test
    void deletingIsSaved() {
        server.createZone("arena", server.world);
        assertTrue(zones.deleteZone("ARENA"));
        assertFalse(zones.deleteZone("arena"));
        zones.saveZones();
        zones.loadZones();
        assertTrue(zones.getZones().isEmpty());
    }

    @Test
    void selectionsDoNotKeepAnUnloadedWorldAlive() {
        UUID admin = UUID.randomUUID();
        World gone = TestServer.world("temporary");
        zones.setPosition(admin, 0, new Location(gone, 1, 1, 1));
        zones.clearSelectionsIn(server.world);
        assertNotNull(zones.getSelection(admin));
        zones.clearSelectionsIn(gone);
        assertNull(zones.getSelection(admin));
    }
}
