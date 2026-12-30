package org.SSoggy.SSoggyPvP.model;

/** A box in one world where PvP is always on, or always off. Both corners belong to it. */
public record PvPZone(String name, Type type, String world, int x1, int y1, int z1, int x2, int y2, int z2) {

    public enum Type { PVP, SAFE }

    public PvPZone {
        if (x1 > x2 || y1 > y2 || z1 > z2) throw new IllegalArgumentException("corners are not sorted");
    }

    /** Creates a zone from any two opposite corners. */
    public static PvPZone between(String name, Type type, String world, int[] a, int[] b) {
        return new PvPZone(name, type, world,
                Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
                Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2]));
    }

    public PvPZone withType(Type newType) {
        return new PvPZone(name, newType, world, x1, y1, z1, x2, y2, z2);
    }

    public boolean contains(String worldName, int x, int y, int z) {
        return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2 && world.equalsIgnoreCase(worldName);
    }

    public long width() {
        return (long) x2 - x1 + 1;
    }

    public long height() {
        return (long) y2 - y1 + 1;
    }

    public long depth() {
        return (long) z2 - z1 + 1;
    }

    /** A double, because a zone may span the whole world. */
    public double volume() {
        return (double) width() * height() * depth();
    }
}
