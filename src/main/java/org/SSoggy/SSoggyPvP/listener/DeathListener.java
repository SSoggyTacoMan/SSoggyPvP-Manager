package org.SSoggy.SSoggyPvP.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.StatusLines;

public class DeathListener implements Listener {

    private final PvPTogglePlugin plugin;

    public DeathListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        FileConfiguration config = plugin.getConfig();
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        Location loc = victim.getLocation();
        boolean playerKill = killer != null && !killer.equals(victim);

        if (playerKill && config.getBoolean("kill-feed.enabled")) {
            broadcast(ConfigUtil.getMessage(config, "messages.kill-feed",
                    "%killer%", killer.getName(),
                    "%victim%", victim.getName(),
                    "%world%", victim.getWorld().getName(),
                    "%x%", String.valueOf(loc.getBlockX()),
                    "%y%", String.valueOf(loc.getBlockY()),
                    "%z%", String.valueOf(loc.getBlockZ())));
        }
        // covers falls, lava and other deaths without a killer too
        if (config.getBoolean("kill-feed.forced-deaths") && plugin.getPvPManager().isForcedPvP(victim)) {
            broadcast(ConfigUtil.getMessage(config, "messages.forced-death",
                    "%victim%", victim.getName(),
                    "%reason%", StatusLines.reason(plugin, victim)));
        }
        if (playerKill) plugin.getPlaytimeManager().handlePvPKill(killer, victim);
    }

    private static void broadcast(String message) {
        if (!message.isEmpty()) Bukkit.broadcastMessage(MessageUtil.colorize(message));
    }
}
