package org.SSoggy.SSoggyPvP.listener;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

public class PlayerListener implements Listener {

    private static final long REMINDER_DELAY_TICKS = 40L;

    private final PvPTogglePlugin plugin;

    public PlayerListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getPvPManager().isForcedByDebt(player)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || !plugin.getPvPManager().isForcedByDebt(player)) return;
            long debt = plugin.getPvPManager().getPlayerData(player.getUniqueId()).getPvpDebtSeconds();
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.debt-join-reminder",
                    "%time%", MessageUtil.formatTime(debt)));
        }, REMINDER_DELAY_TICKS);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        plugin.getPvPManager().requestSave();
        plugin.getPlaytimeManager().handleQuit(playerId);
        plugin.getScoreboardManager().handleQuit(playerId);
        plugin.getZoneManager().clearSelection(playerId);
    }
}
