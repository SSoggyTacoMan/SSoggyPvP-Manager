package org.SSoggy.SSoggyPvP.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

public class DeathListener implements Listener {

    private final PvPTogglePlugin plugin;
    private boolean killFeedEnabled;

    public DeathListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        this.killFeedEnabled = plugin.getConfig().getBoolean("kill-feed.enabled", true);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!killFeedEnabled) return;

        Player victim = event.getEntity();
        Location loc = victim.getLocation();
        Player killer = victim.getKiller();

        // only real PvP kills get a kill-feed line - both sides must have PvP effectively enabled
        if (killer != null && !killer.equals(victim)
                && plugin.getPvPManager().isEffectivePvPEnabled(killer)
                && plugin.getPvPManager().isEffectivePvPEnabled(victim)) {
            String world = loc.getWorld() != null ? loc.getWorld().getName() : "unknown";

            String killMsg = ConfigUtil.getMessage(plugin.getConfig(), "messages.kill-feed",
                    "&c⚔ &f%killer% &7slain &f%victim% &7at &f%world% %x%, %y%, %z%")
                    .replace("%killer%", killer.getName())
                    .replace("%victim%", victim.getName())
                    .replace("%world%", world)
                    .replace("%x%", String.valueOf(loc.getBlockX()))
                    .replace("%y%", String.valueOf(loc.getBlockY()))
                    .replace("%z%", String.valueOf(loc.getBlockZ()));
            Bukkit.broadcastMessage(MessageUtil.colorize(killMsg));
        }

        // any death while forced into PvP (zone or debt) gets the distinct announcement,
        // including falls and other environmental deaths with no killer
        if (plugin.getPvPManager().isForcedPvP(victim)) {
            String forcedMsg = ConfigUtil.getMessage(plugin.getConfig(), "messages.forced-death",
                    "&4☠ &f%victim% &cdied in forced PvP &7(%reason%&7)")
                    .replace("%victim%", victim.getName())
                    .replace("%reason%", plugin.getZoneManager().isInForcedPvPZone(loc) ? "zone" : "playtime debt");
            Bukkit.broadcastMessage(MessageUtil.colorize(forcedMsg));
        }
    }
}
