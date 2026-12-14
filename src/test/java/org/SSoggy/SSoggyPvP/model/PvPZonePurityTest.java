package org.SSoggy.SSoggyPvP.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PvPZonePurityTest {

    private final PvPZone arena = new PvPZone("arena", "world",
            new PvPZone.Corners(10, 64, 10, 20, 70, 20));
    private final PvPZone overlapping = new PvPZone("overlap", "world",
            new PvPZone.Corners(15, 60, 15, 30, 80, 30));
    private final PvPZone otherWorld = new PvPZone("nether", "world_nether",
            new PvPZone.Corners(10, 64, 10, 20, 70, 20));

    @Test
    void insideEdgesAndCornersAreInclusive() {
        assertTrue(arena.contains("world", 15, 67, 15)); // inside
        assertTrue(arena.contains("world", 10, 64, 10)); // min corner
        assertTrue(arena.contains("world", 20, 70, 20)); // max corner
        assertTrue(arena.contains("world", 10, 67, 15)); // x min face
        assertTrue(arena.contains("world", 20, 67, 15)); // x max face
        assertTrue(arena.contains("world", 15, 64, 15)); // y min face
        assertTrue(arena.contains("world", 15, 70, 15)); // y max face
        assertTrue(arena.contains("world", 15, 67, 10)); // z min face
        assertTrue(arena.contains("world", 15, 67, 20)); // z max face
    }

    @Test
    void oneBlockOutsideAnyFaceIsOutside() {
        assertFalse(arena.contains("world", 9, 67, 15));
        assertFalse(arena.contains("world", 21, 67, 15));
        assertFalse(arena.contains("world", 15, 63, 15));
        assertFalse(arena.contains("world", 15, 71, 15));
        assertFalse(arena.contains("world", 15, 67, 9));
        assertFalse(arena.contains("world", 15, 67, 21));
    }

    @Test
    void wrongOrNullWorldIsOutsideEvenAtSameCoordinates() {
        assertFalse(arena.contains("world_nether", 15, 67, 15));
        assertFalse(arena.contains(null, 15, 67, 15));
        assertFalse(arena.contains("world", 15, 67, 15) && arena.contains("world_nether", 15, 67, 15));
    }

    @Test
    void reversedCornersAreNormalized() {
        PvPZone reversed = new PvPZone("rev", "world",
                new PvPZone.Corners(20, 70, 20, 10, 64, 10));
        assertEquals(10, reversed.getX1());
        assertEquals(64, reversed.getY1());
        assertEquals(10, reversed.getZ1());
        assertEquals(20, reversed.getX2());
        assertEquals(70, reversed.getY2());
        assertEquals(20, reversed.getZ2());
        assertTrue(reversed.contains("world", 15, 67, 15));
    }

    @Test
    void overlappingZonesBothContainSharedBlocks() {
        assertTrue(arena.overlaps(overlapping));
        assertTrue(overlapping.overlaps(arena));
        assertTrue(arena.contains("world", 15, 65, 15));
        assertTrue(overlapping.contains("world", 15, 65, 15));

        PvPZone disjoint = new PvPZone("far", "world", new PvPZone.Corners(100, 64, 100, 110, 70, 110));
        assertFalse(arena.overlaps(disjoint));
        assertFalse(arena.overlaps(null));
    }

    @Test
    void touchingEdgesOverlapButDifferentWorldsDoNot() {
        PvPZone touching = new PvPZone("touch", "world", new PvPZone.Corners(20, 64, 10, 25, 70, 20));
        assertTrue(arena.overlaps(touching));
        assertTrue(arena.contains("world", 20, 65, 15));
        assertTrue(touching.contains("world", 20, 65, 15));

        assertFalse(arena.overlaps(otherWorld));
        assertTrue(otherWorld.contains("world_nether", 15, 67, 15));
        assertFalse(otherWorld.contains("world", 15, 67, 15));
    }
}
