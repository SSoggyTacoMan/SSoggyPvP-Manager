package org.SSoggy.SSoggyPvP.util;

import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class SoundUtil {

    private SoundUtil() {}

    /**
     * Plays the sound configured at {@code sounds.<key>} for the player.
     * Does nothing when sounds are disabled, the key is missing/empty,
     * or the configured name is not a valid Bukkit sound.
     */
    public static void playConfigured(Player player, FileConfiguration config, String key) {
        if (player == null || config == null || key == null) return;
        if (!config.getBoolean("sounds.enabled", true)) return;

        String name = config.getString("sounds." + key);
        if (name == null || name.isBlank()) return;

        Sound sound;
        try {
            // Locale.ROOT: a Turkish locale would turn "i" into "İ" and break the lookup
            sound = Sound.valueOf(name.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return; // unknown sound name - silently skip
        }
        player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
    }
}
