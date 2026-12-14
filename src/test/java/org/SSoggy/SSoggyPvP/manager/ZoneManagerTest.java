package org.SSoggy.SSoggyPvP.manager;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ZoneManagerTest {

    @Mock
    private PvPTogglePlugin plugin;

    private ZoneManager zoneManager;
    private MockedStatic<Bukkit> mockedBukkit;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mockedBukkit = mockStatic(Bukkit.class);
        BukkitScheduler mockScheduler = mock(BukkitScheduler.class);
        mockedBukkit.when(Bukkit::getScheduler).thenReturn(mockScheduler);

        zoneManager = new ZoneManager(plugin);
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
    }

    @Test
    void testIsInForcedPvPZone_NullLocation() {
        assertFalse(zoneManager.isInForcedPvPZone(null));
    }

    @Test
    void testIsInForcedPvPZone_NullWorld() {
        Location loc = new Location(null, 10, 10, 10);
        assertFalse(zoneManager.isInForcedPvPZone(loc));
    }

    @Test
    void testIsInForcedPvPZone_EmptyZones() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location loc = new Location(world, 10, 10, 10);

        assertFalse(zoneManager.isInForcedPvPZone(loc));
    }

    @Test
    void testIsInForcedPvPZone_InZone() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));

        assertTrue(zoneManager.createZone("testZone", playerId));

        Location inside = new Location(world, 10, 10, 10);
        assertTrue(zoneManager.isInForcedPvPZone(inside));
    }

    @Test
    void testIsInForcedPvPZone_OutsideZone() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));

        assertTrue(zoneManager.createZone("testZone", playerId));

        Location outside = new Location(world, 30, 30, 30);
        assertFalse(zoneManager.isInForcedPvPZone(outside));
    }

    @Test
    void testCreateZone_InvalidNameRejected() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));

        // dots would corrupt the zones.yml path structure
        assertFalse(zoneManager.createZone("evil.name", playerId));
        assertFalse(zoneManager.createZone("../escape", playerId));
        assertFalse(zoneManager.createZone("", playerId));
        assertFalse(zoneManager.createZone("has space", playerId));
        assertNull(zoneManager.getZone("evil.name"));
    }

    @Test
    void testIsValidZoneName() {
        assertTrue(ZoneManager.isValidZoneName("arena"));
        assertTrue(ZoneManager.isValidZoneName("PvP-Zone_01"));
        assertFalse(ZoneManager.isValidZoneName(null));
        assertFalse(ZoneManager.isValidZoneName(""));
        assertFalse(ZoneManager.isValidZoneName("a.b"));
        assertFalse(ZoneManager.isValidZoneName("a/b"));
        assertFalse(ZoneManager.isValidZoneName("way_too_long_zone_name_over_32_chars"));
    }

    @Test
    void testGetZoneAt() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));
        assertTrue(zoneManager.createZone("arena", playerId));

        PvPZone at = zoneManager.getZoneAt(new Location(world, 10, 10, 10));
        assertNotNull(at);
        assertEquals("arena", at.getName());
        assertNull(zoneManager.getZoneAt(new Location(world, 50, 50, 50)));
        assertNull(zoneManager.getZoneAt(null));
    }

    @Test
    void testCreateZone_ClearsSelection() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));

        assertTrue(zoneManager.createZone("testZone", playerId));
        assertNull(zoneManager.getSelection(playerId)); // selection consumed by create
    }

    @Test
    void testOverlappingZonesContainSharedBlockAndFirstZoneWinsLookup() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));
        assertTrue(zoneManager.createZone("first", playerId));
        zoneManager.setPosition(playerId, 0, new Location(world, 10, 10, 10));
        zoneManager.setPosition(playerId, 1, new Location(world, 30, 30, 30));
        assertTrue(zoneManager.createZone("second", playerId));

        Location shared = new Location(world, 15, 15, 15);
        assertTrue(zoneManager.isInForcedPvPZone(shared));
        assertEquals("first", zoneManager.getZoneAt(shared).getName());
        assertTrue(zoneManager.getZone("first").overlaps(zoneManager.getZone("second")));
        assertTrue(zoneManager.isInForcedPvPZone(new Location(world, 25, 25, 25)));
    }

    @Test
    void testDeleteZoneWhileInsideRemovesProtectionAndCacheImmediately() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));
        assertTrue(zoneManager.createZone("arena", playerId));

        Location inside = new Location(world, 10, 10, 10);
        assertTrue(zoneManager.isInForcedPvPZone(inside)); // populates cache
        assertTrue(zoneManager.deleteZone("arena"));
        assertFalse(zoneManager.isInForcedPvPZone(inside), "deleted zone must no longer protect players inside");
        assertNull(zoneManager.getZoneAt(inside));
    }

    @Test
    void testRecreatingZoneReplacesBoundsAndClearsCachedContainment() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 20, 20, 20));
        assertTrue(zoneManager.createZone("arena", playerId));
        Location oldPoint = new Location(world, 15, 15, 15);
        assertTrue(zoneManager.isInForcedPvPZone(oldPoint)); // cached

        zoneManager.setPosition(playerId, 0, new Location(world, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world, 5, 5, 5));
        assertTrue(zoneManager.createZone("arena", playerId));

        assertFalse(zoneManager.isInForcedPvPZone(oldPoint));
        assertTrue(zoneManager.isInForcedPvPZone(new Location(world, 2, 2, 2)));
        assertEquals(1, zoneManager.getZones().size());
    }

    @Test
    void testIsInForcedPvPZone_DifferentWorld() {
        World world1 = mock(World.class, "world1");
        when(world1.getName()).thenReturn("world");

        World world2 = mock(World.class, "world2");
        when(world2.getName()).thenReturn("world_nether");

        UUID playerId = UUID.randomUUID();
        zoneManager.setPosition(playerId, 0, new Location(world1, 0, 0, 0));
        zoneManager.setPosition(playerId, 1, new Location(world1, 20, 20, 20));

        assertTrue(zoneManager.createZone("testZone", playerId));

        Location otherWorldLoc = new Location(world2, 10, 10, 10);
        assertFalse(zoneManager.isInForcedPvPZone(otherWorldLoc));
    }
}
