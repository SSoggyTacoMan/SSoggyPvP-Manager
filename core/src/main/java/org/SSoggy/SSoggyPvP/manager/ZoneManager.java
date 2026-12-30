package org.SSoggy.SSoggyPvP.manager;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.YamlStore;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

/** Keeps the zones and zones.yml, and the corners admins have selected with the wand. */
public final class ZoneManager {

    private static final String FILE = "zones.yml";
    private static final List<String> COORDINATES = List.of("x1", "y1", "z1", "x2", "y2", "z2");
    // zone names become YAML keys, so restrict them to safe characters
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    /** Lower and higher than any world can be built. */
    private static final int BOTTOM = -2048;
    private static final int TOP = 2048;

    /** Two corners picked with the wand. A corner is null until it is picked. */
    public static final class Selection {
        private final String[] worlds = new String[2];
        private final int[][] corners = new int[2][];

        public boolean isComplete() {
            return corners[0] != null && corners[1] != null && worlds[0].equals(worlds[1]);
        }

        public String world() {
            return worlds[0];
        }

        public int[] corner(int index) {
            return corners[index];
        }
    }

    private final PvPCore core;
    private final Map<UUID, Selection> selections = new HashMap<>();
    private final Object lock = new Object(); // guards zones, dirty and zones.yml
    private final Map<String, PvPZone> zones = new LinkedHashMap<>(); // key = lowercase name
    private volatile List<PvPZone> zoneList = List.of();
    private boolean dirty; // zones changed since the last read or write of zones.yml

    public ZoneManager(PvPCore core) {
        this.core = core;
    }

    public void select(UUID playerId, int corner, String world, int x, int y, int z) {
        Selection selection = selections.computeIfAbsent(playerId, id -> new Selection());
        selection.worlds[corner] = world;
        selection.corners[corner] = new int[]{x, y, z};
    }

    /** Returns null when the player has not used the wand. */
    public Selection selection(UUID playerId) {
        return selections.get(playerId);
    }

    public void clearSelection(UUID playerId) {
        selections.remove(playerId);
    }

    public static boolean isValidName(String name) {
        return NAME.matcher(name).matches();
    }

    /** Creates a zone from the player's selection and consumes it. Returns null without a full selection. */
    public PvPZone create(String name, PvPZone.Type type, boolean fullHeight, UUID playerId) {
        Selection selection = selections.get(playerId);
        if (!isValidName(name) || selection == null || !selection.isComplete()) return null;
        int[] a = selection.corners[0].clone();
        int[] b = selection.corners[1].clone();
        if (fullHeight) {
            a[1] = BOTTOM;
            b[1] = TOP;
        }
        PvPZone zone = PvPZone.between(name, type, selection.world(), a, b);
        selections.remove(playerId);
        put(zone);
        return zone;
    }

    public void put(PvPZone zone) {
        synchronized (lock) {
            zones.put(key(zone.name()), zone);
            changed();
        }
    }

    public boolean delete(String name) {
        synchronized (lock) {
            if (zones.remove(key(name)) == null) return false;
            changed();
            return true;
        }
    }

    private void changed() {
        zoneList = List.copyOf(zones.values());
        dirty = true;
        core.platform().runAsync(this::save);
    }

    /** Returns null when there is no zone with that name. */
    public PvPZone get(String name) {
        synchronized (lock) {
            return zones.get(key(name));
        }
    }

    public List<PvPZone> all() {
        return zoneList;
    }

    public List<String> names() {
        return zoneList.stream().map(PvPZone::name).toList();
    }

    public PvPZone at(PvPPlayer player) {
        return at(player.world(), player.x(), player.y(), player.z());
    }

    /** Returns the zone at a block, or null. Where zones overlap, the smallest one counts. */
    public PvPZone at(String world, int x, int y, int z) {
        PvPZone found = null;
        for (PvPZone zone : zoneList) {
            if (zone.contains(world, x, y, z) && (found == null || zone.volume() < found.volume())) found = zone;
        }
        return found;
    }

    /** Reads zones.yml. Keeps the zones already in memory when the file cannot be read. */
    public void load() {
        Logger logger = core.platform().logger();
        synchronized (lock) {
            // a zone created moments ago may still be waiting for its async save
            save();
            if (dirty) {
                logger.warning("Keeping in-memory zones because unsaved changes could not be written to zones.yml.");
                return;
            }
            Map<String, Object> root = YamlStore.load(core.file(FILE), logger);
            if (root == null) return;
            zones.clear();
            Map<String, Object> section = YamlStore.section(root, "zones");
            for (String key : section.keySet()) {
                PvPZone zone = read(key, YamlStore.section(section, key), logger);
                if (zone != null) zones.put(key(zone.name()), zone);
            }
            zoneList = List.copyOf(zones.values());
            logger.log(Level.INFO, "Loaded {0} zone(s).", String.valueOf(zones.size()));
        }
    }

    private static PvPZone read(String key, Map<String, Object> saved, Logger logger) {
        PvPZone.Type type = switch (String.valueOf(saved.getOrDefault("type", "pvp")).toLowerCase(Locale.ROOT)) {
            case "pvp" -> PvPZone.Type.PVP;
            case "safe" -> PvPZone.Type.SAFE;
            default -> null;
        };
        if (type == null || !(saved.get("world") instanceof String world)
                || !COORDINATES.stream().allMatch(name -> saved.get(name) instanceof Integer)) {
            logger.log(Level.WARNING, "Skipping zone ''{0}'' in zones.yml: it needs a world, whole-number"
                    + " x1 y1 z1 x2 y2 z2, and a type of pvp or safe.", key);
            return null;
        }
        int[] c = COORDINATES.stream().mapToInt(name -> (Integer) saved.get(name)).toArray();
        return PvPZone.between(String.valueOf(saved.getOrDefault("name", key)), type, world,
                new int[]{c[0], c[1], c[2]}, new int[]{c[3], c[4], c[5]});
    }

    /** Writes zones.yml if zones changed in game, so hand edits are never overwritten by an autosave. */
    public void save() {
        synchronized (lock) {
            if (!dirty) return;
            Map<String, Object> section = new LinkedHashMap<>();
            zones.forEach((key, zone) -> {
                Map<String, Object> saved = new LinkedHashMap<>();
                saved.put("name", zone.name());
                saved.put("type", zone.type().name().toLowerCase(Locale.ROOT));
                saved.put("world", zone.world());
                saved.put("x1", zone.x1());
                saved.put("y1", zone.y1());
                saved.put("z1", zone.z1());
                saved.put("x2", zone.x2());
                saved.put("y2", zone.y2());
                saved.put("z2", zone.z2());
                section.put(key, saved);
            });
            dirty = !YamlStore.save(Map.of("zones", section), core.file(FILE), core.platform().logger());
        }
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
