package org.SSoggy.SSoggyPvP.util;

import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public final class ConfigUtil {

    private static final Material DEFAULT_WAND = Material.BLAZE_ROD;

    private ConfigUtil() {}

    public static Material getWandMaterial(FileConfiguration config) {
        String name = config.getString("zone-wand-material");
        Material material = name == null ? null : Material.matchMaterial(name.trim());
        return material == null || material.isAir() || !material.isItem() ? DEFAULT_WAND : material;
    }

    /**
     * Reads a text from the config and fills in {@code placeholders}, a flat list of key/value pairs.
     * Keys missing from the server's config.yml fall back to the one bundled in the jar.
     */
    public static String getMessage(FileConfiguration config, String key, String... placeholders) {
        String text = config.getString(key);
        if (text == null) return "";
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace(placeholders[i], placeholders[i + 1]);
        }
        return text;
    }

    /** Reads an enum constant, warning and using {@code fallback} when the value is unknown. */
    public static <E extends Enum<E>> E getEnum(FileConfiguration config, String key, Class<E> type,
                                                E fallback, Logger logger) {
        String value = config.getString(key);
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            logger.log(Level.WARNING, "Unknown value ''{0}'' for ''{1}'' in config.yml, using {2}.",
                    new Object[]{value, key, fallback});
            return fallback;
        }
    }

    /** Reads a whole number, warning and using {@code fallback} when it is below {@code min}. */
    public static long getAtLeast(FileConfiguration config, String key, long min, long fallback, Logger logger) {
        long value = config.getLong(key);
        if (value >= min) return value;
        logger.log(Level.WARNING, "Invalid value {0} for ''{1}'' in config.yml, using {2}.",
                new Object[]{String.valueOf(value), key, String.valueOf(fallback)});
        return fallback;
    }
}
