package org.SSoggy.SSoggyPvP.util;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public final class ConfigUtil {

    private ConfigUtil() {}

    public static Material getWandMaterial(FileConfiguration config) {
        try {
            String matConfig = config.getString("zone-wand-material");
            return Material.valueOf((matConfig != null ? matConfig : "BLAZE_ROD")
                    .toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Material.BLAZE_ROD;
        }
    }

    /**
     * Reads a message template from config, falling back to {@code def} when the key
     * is missing or the config returns null (e.g. mocked configs in tests).
     */
    public static String getMessage(FileConfiguration config, String key, String def) {
        String value = config.getString(key, def);
        return Objects.requireNonNullElse(value, def);
    }
}
