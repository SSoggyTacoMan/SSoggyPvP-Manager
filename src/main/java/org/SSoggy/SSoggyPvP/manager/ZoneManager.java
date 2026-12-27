package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.YamlStore;

public class ZoneManager {

    private static final String ZONES_FILE = "zones.yml";
    private static final List<String> COORDINATE_KEYS = List.of("x1", "y1", "z1", "x2", "y2", "z2");
    // zone names become YAML keys, so restrict them to safe characters
    private static final Pattern ZONE_NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    private final PvPTogglePlugin plugin;
    private final Map<UUID, Location[]> selections = new HashMap<>(); // [0]=pos1, [1]=pos2
    private final Object lock = new Object(); // guards zones, dirty and zones.yml
    private final Map<String, PvPZone> zones = new LinkedHashMap<>(); // key = lowercase name
    private volatile List<PvPZone> zoneList = List.of();
    private boolean dirty; // zones changed since the last read or write of zones.yml

    public ZoneManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    public void setPosition(UUID playerId, int positionIndex, Location loc) {
        selections.computeIfAbsent(playerId, k -> new Location[2])[positionIndex] = loc.clone();
    }

    public Location[] getSelection(UUID playerId) {
        return selections.get(playerId);
    }

    public void clearSelection(UUID playerId) {
        selections.remove(playerId);
    }

    /** Drops selections that point into a world that is going away. */
    public void clearSelectionsIn(World world) {
        selections.values().removeIf(sel ->
                (sel[0] != null && world.equals(sel[0].getWorld())) || (sel[1] != null && world.equals(sel[1].getWorld())));
    }

    public static boolean isValidZoneName(String name) {
        return name != null && ZONE_NAME_PATTERN.matcher(name).matches();
    }

    /** Creates a zone from the player's wand selection and consumes that selection. */
    public boolean createZone(String name, UUID playerUUID) {
        if (!isValidZoneName(name)) return false;
        Location[] selection = selections.get(playerUUID);
        if (selection == null || selection[0] == null || selection[1] == null) return false;
        World world = selection[0].getWorld();
        if (world == null || !world.equals(selection[1].getWorld())) return false;

        PvPZone zone = new PvPZone(name, world.getName(), new PvPZone.Corners(
                selection[0].getBlockX(), selection[0].getBlockY(), selection[0].getBlockZ(),
                selection[1].getBlockX(), selection[1].getBlockY(), selection[1].getBlockZ()));
        synchronized (lock) {
            zones.put(key(name), zone);
            zoneList = List.copyOf(zones.values());
            dirty = true;
        }
        selections.remove(playerUUID);
        saveZonesAsync();
        return true;
    }

    public boolean deleteZone(String name) {
        synchronized (lock) {
            if (zones.remove(key(name)) == null) return false;
            zoneList = List.copyOf(zones.values());
            dirty = true;
        }
        saveZonesAsync();
        return true;
    }

    public PvPZone getZone(String name) {
        synchronized (lock) {
            return zones.get(key(name));
        }
    }

    public Collection<PvPZone> getZones() {
        return zoneList;
    }

    public List<String> getZoneNames() {
        return zoneList.stream().map(PvPZone::getName).toList();
    }

    /** Returns the first forced zone containing the location, or null. */
    public PvPZone getZoneAt(Location location) {
        for (PvPZone zone : zoneList) {
            if (zone.contains(location)) return zone;
        }
        return null;
    }

    public boolean isInForcedPvPZone(Location location) {
        return getZoneAt(location) != null;
    }

    /** Reads zones.yml. Keeps the zones already in memory when the file cannot be read. */
    public void loadZones() {
        synchronized (lock) {
            // a zone created moments ago may still be waiting for its async save
            saveZones();
            YamlConfiguration config = YamlStore.load(zonesFile(), plugin.getLogger());
            if (config == null) return;

            zones.clear();
            ConfigurationSection section = config.getConfigurationSection("zones");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    PvPZone zone = readZone(key, section.getConfigurationSection(key));
                    if (zone != null) zones.put(key(key), zone);
                }
            }
            zoneList = List.copyOf(zones.values());
            plugin.getLogger().log(Level.INFO, "Loaded {0} PvP zone(s).", zones.size());
        }
    }

    private PvPZone readZone(String key, ConfigurationSection section) {
        if (section == null || !section.isString("world") || !COORDINATE_KEYS.stream().allMatch(section::isInt)) {
            plugin.getLogger().log(Level.WARNING,
                    "Skipping zone ''{0}'' in zones.yml: it needs a world and whole-number x1 y1 z1 x2 y2 z2.", key);
            return null;
        }
        return new PvPZone(section.getString("name", key), section.getString("world"), new PvPZone.Corners(
                section.getInt("x1"), section.getInt("y1"), section.getInt("z1"),
                section.getInt("x2"), section.getInt("y2"), section.getInt("z2")));
    }

    /** Writes zones.yml if zones changed in game, so hand edits are never overwritten by an autosave. */
    public void saveZones() {
        synchronized (lock) {
            if (!dirty) return;
            YamlConfiguration config = new YamlConfiguration();
            for (Map.Entry<String, PvPZone> entry : zones.entrySet()) {
                PvPZone zone = entry.getValue();
                String path = "zones." + entry.getKey();
                config.set(path + ".name", zone.getName());
                config.set(path + ".world", zone.getWorldName());
                config.set(path + ".x1", zone.getX1());
                config.set(path + ".y1", zone.getY1());
                config.set(path + ".z1", zone.getZ1());
                config.set(path + ".x2", zone.getX2());
                config.set(path + ".y2", zone.getY2());
                config.set(path + ".z2", zone.getZ2());
            }
            dirty = !YamlStore.save(config, zonesFile(), plugin.getLogger());
        }
    }

    private void saveZonesAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::saveZones);
    }

    private File zonesFile() {
        return new File(plugin.getDataFolder(), ZONES_FILE);
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
