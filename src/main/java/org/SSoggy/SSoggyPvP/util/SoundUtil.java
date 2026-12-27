package org.SSoggy.SSoggyPvP.util;

import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class SoundUtil {

    private SoundUtil() {}

    /**
     * Plays the sound at {@code sounds.<key>}: a Bukkit name such as {@code UI_BUTTON_CLICK}, or a
     * sound key such as {@code ui.button.click} or {@code mypack:airhorn}. Empty or unknown = silent.
     */
    public static void playConfigured(Player player, FileConfiguration config, String key) {
        if (!config.getBoolean("sounds.enabled")) return;
        String name = config.getString("sounds." + key);
        if (name == null || name.isBlank()) return;

        if (isSoundKey(name)) {
            player.playSound(player.getLocation(), name.trim().toLowerCase(Locale.ROOT), 1.0f, 1.0f);
            return;
        }
        Sound sound = parse(name);
        if (sound != null) player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
    }

    /** Logs every configured sound name the server does not know. */
    public static void warnAboutUnknownSounds(FileConfiguration config, Logger logger) {
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            String name = section.getString(key);
            if (key.equals("enabled") || name == null || name.isBlank() || isSoundKey(name)) continue;
            if (parse(name) == null) {
                logger.log(Level.WARNING, "Unknown sound ''{0}'' for ''sounds.{1}'' in config.yml, it will be silent.",
                        new Object[]{name, key});
            }
        }
    }

    private static boolean isSoundKey(String name) {
        return name.indexOf('.') >= 0 || name.indexOf(':') >= 0;
    }

    private static Sound parse(String name) {
        try {
            return Sound.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
