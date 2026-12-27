package org.SSoggy.SSoggyPvP.util;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class TitleUtil {

    private TitleUtil() {}

    /** Shows the title at {@code titles.<key>}. {@code placeholders} is a flat list of key/value pairs. */
    public static void send(Player player, FileConfiguration config, String key, String... placeholders) {
        if (!config.getBoolean("titles.enabled")) return;

        String title = ConfigUtil.getMessage(config, "titles." + key + ".title", placeholders);
        String subtitle = ConfigUtil.getMessage(config, "titles." + key + ".subtitle", placeholders);
        if (title.isEmpty() && subtitle.isEmpty()) return;

        player.sendTitle(MessageUtil.colorize(title), MessageUtil.colorize(subtitle),
                Math.max(0, config.getInt("titles.fade-in")),
                Math.max(0, config.getInt("titles.stay")),
                Math.max(0, config.getInt("titles.fade-out")));
    }
}
