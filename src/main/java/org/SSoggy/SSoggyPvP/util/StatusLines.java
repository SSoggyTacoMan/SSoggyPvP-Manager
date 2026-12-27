package org.SSoggy.SSoggyPvP.util;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;

/** The status shown by {@code /pvp status}, the menu and the sidebar, built from {@code status.*}. */
public final class StatusLines {

    private StatusLines() {}

    /** Returns colorized lines. Lines whose text is empty in the config are left out. */
    public static List<String> build(PvPTogglePlugin plugin, Player player) {
        FileConfiguration config = plugin.getConfig();
        PvPManager pvp = plugin.getPvPManager();
        PlayerData data = pvp.getPlayerData(player.getUniqueId());
        boolean forced = pvp.isForcedPvP(player);
        List<String> lines = new ArrayList<>();

        add(lines, config, "pvp", "%state%", onOff(config, forced || data.isPvpEnabled()));
        if (forced) {
            add(lines, config, "forced", "%reason%", reason(plugin, player));
            add(lines, config, "toggle", "%state%", onOff(config, data.isPvpEnabled()));
        }
        if (pvp.isForcedByDebt(player)) {
            add(lines, config, "debt", "%time%", MessageUtil.formatTime(data.getPvpDebtSeconds()));
        } else {
            long next = plugin.getPlaytimeManager().getSecondsUntilForcedPvP(player);
            if (next >= 0) add(lines, config, "next-forced", "%time%", MessageUtil.formatTime(next));
        }
        long combat = pvp.getCombatRemainingSeconds(player);
        if (combat > 0) add(lines, config, "combat", "%time%", MessageUtil.formatTime(combat));
        add(lines, config, "playtime", "%time%", MessageUtil.formatTime(data.getTotalPlaytimeSeconds()));
        return lines;
    }

    /** Why the player is forced into PvP. A zone wins over playtime debt. */
    public static String reason(PvPTogglePlugin plugin, Player player) {
        return ConfigUtil.getMessage(plugin.getConfig(),
                plugin.getPvPManager().isForcedByZone(player) ? "status.reason-zone" : "status.reason-playtime");
    }

    public static String onOff(FileConfiguration config, boolean on) {
        return ConfigUtil.getMessage(config, on ? "status.on" : "status.off");
    }

    private static void add(List<String> lines, FileConfiguration config, String key, String placeholder, String value) {
        String line = ConfigUtil.getMessage(config, "status." + key, placeholder, value);
        if (!line.isEmpty()) lines.add(MessageUtil.colorize(line));
    }
}
