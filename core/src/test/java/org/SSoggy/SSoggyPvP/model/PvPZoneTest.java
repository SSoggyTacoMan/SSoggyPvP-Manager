package org.SSoggy.SSoggyPvP.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PvPZoneTest {

    @Test
    void betweenSortsOppositeCorners() {
        PvPZone zone = PvPZone.between("Arena", PvPZone.Type.PVP, "world",
                new int[]{10, 20, 30}, new int[]{-2, 5, 8});

        assertEquals(new PvPZone("Arena", PvPZone.Type.PVP, "world", -2, 5, 8, 10, 20, 30), zone);
    }

    @Test
    void constructorRejectsUnsortedCorners() {
        assertThrows(IllegalArgumentException.class, () -> new PvPZone(
                "bad", PvPZone.Type.PVP, "world", 2, 0, 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new PvPZone(
                "bad", PvPZone.Type.PVP, "world", 0, 2, 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new PvPZone(
                "bad", PvPZone.Type.PVP, "world", 0, 0, 2, 1, 1, 1));
    }

    @Test
    void containsIncludesBoundariesAndIgnoresWorldCase() {
        PvPZone zone = PvPZone.between("Arena", PvPZone.Type.PVP, "World",
                new int[]{0, 0, 0}, new int[]{10, 20, 30});

        assertTrue(zone.contains("wORLD", 0, 0, 0));
        assertTrue(zone.contains("world", 10, 20, 30));
        assertFalse(zone.contains("world", -1, 0, 0));
        assertFalse(zone.contains("world", 11, 0, 0));
        assertFalse(zone.contains("world", 0, -1, 0));
        assertFalse(zone.contains("world", 0, 21, 0));
        assertFalse(zone.contains("world", 0, 0, -1));
        assertFalse(zone.contains("world", 0, 0, 31));
        assertFalse(zone.contains("nether", 5, 5, 5));
    }

    @Test
    void dimensionsAreInclusiveAndVolumeUsesAllAxes() {
        PvPZone zone = new PvPZone("box", PvPZone.Type.SAFE, "world", 0, 0, 0, 2, 3, 4);

        assertEquals(3L, zone.width());
        assertEquals(4L, zone.height());
        assertEquals(5L, zone.depth());
        assertEquals(60.0, zone.volume());
    }

    @Test
    void dimensionsUseLongArithmeticForFullWorldCoordinates() {
        PvPZone zone = new PvPZone("huge", PvPZone.Type.PVP, "world",
                Integer.MIN_VALUE, 0, 0, Integer.MAX_VALUE, 0, 0);

        assertEquals(4_294_967_296L, zone.width());
        assertEquals(1L, zone.height());
        assertEquals(1L, zone.depth());
        assertEquals(4_294_967_296.0, zone.volume());
    }

    @Test
    void withTypeChangesOnlyTheType() {
        PvPZone original = new PvPZone("Arena", PvPZone.Type.PVP, "world", 1, 2, 3, 4, 5, 6);

        PvPZone changed = original.withType(PvPZone.Type.SAFE);

        assertEquals(PvPZone.Type.PVP, original.type());
        assertEquals(new PvPZone("Arena", PvPZone.Type.SAFE, "world", 1, 2, 3, 4, 5, 6), changed);
    }
}
