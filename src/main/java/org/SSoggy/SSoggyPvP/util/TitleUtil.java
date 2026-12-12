package org.SSoggy.SSoggyPvP.util;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class TitleUtil {

    private TitleUtil() {}

    /**
     * Sends a big center-screen title if titles are enabled.
     * {@code placeholders} is a flat list of key/value pairs (e.g. "%time%", "1m 20s").
     */
    public static void send(Player player, FileConfiguration config, String key,
                            String defTitle, String defSubtitle, String... placeholders) {
        if (player == null || config == null) return;
        if (!config.getBoolean("titles.enabled", true)) return;

        String title = ConfigUtil.getMessage(config, "titles." + key + ".title", defTitle);
        String subtitle = ConfigUtil.getMessage(config, "titles." + key + ".subtitle", defSubtitle);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            title = title.replace(placeholders[i], placeholders[i + 1]);
            subtitle = subtitle.replace(placeholders[i], placeholders[i + 1]);
        }

        int fadeIn = Math.max(0, config.getInt("titles.fade-in", 10));
        int stay = Math.max(0, config.getInt("titles.stay", 40));
        int fadeOut = Math.max(0, config.getInt("titles.fade-out", 10));
        player.sendTitle(MessageUtil.colorize(title), MessageUtil.colorize(subtitle), fadeIn, stay, fadeOut);
    }
}
