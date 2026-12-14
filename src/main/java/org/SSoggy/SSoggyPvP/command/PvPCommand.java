package org.SSoggy.SSoggyPvP.command;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.SoundUtil;

// /pvp on|off|toggle|status|menu|board
public class PvPCommand implements TabExecutor {

    private final PvPTogglePlugin plugin;

    public PvPCommand(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "&cThis command can only be used by players.");
            return true;
        }
        if (!player.hasPermission("pvptoggle.use")) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.no-permission",
                    "&4&l✘ &cYou don't have permission to do that!"));
            return true;
        }

        if (args.length == 0) {
            showStatus(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "on"     -> toggleOn(player);
            case "off"    -> toggleOff(player);
            case "toggle" -> toggle(player);
            case "status" -> showStatus(player);
            case "menu", "gui" -> openMenu(player);
            case "board"  -> toggleBoard(player);
            default       -> sendUsage(player, label);
        }
        return true;
    }

    private void sendUsage(Player player, String label) {
        MessageUtil.send(player, "&cUsage: /" + label + " <on|off|toggle|status|menu|board>");
    }

    private void openMenu(Player player) {
        if (!plugin.getConfig().getBoolean("gui.enabled", true)) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.gui-disabled",
                    "&cThe PvP menu is disabled on this server."));
            return;
        }
        SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
        PvPMenu.open(plugin, player);
    }

    private void toggleBoard(Player player) {
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        boolean enabled = !data.isScoreboardEnabled();
        data.setScoreboardEnabled(enabled);
        plugin.getScoreboardManager().updatePlayer(player);
        MessageUtil.send(player, enabled
                ? "&aScoreboard sidebar enabled."
                : "&cScoreboard sidebar disabled.");
        SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
    }

    public void toggle(Player player) {
        if (plugin.getPvPManager().getPlayerData(player.getUniqueId()).isPvpEnabled()) {
            toggleOff(player);
        } else {
            toggleOn(player);
        }
    }

    private void toggleOn(Player player) {
        if (plugin.getPvPManager().isForcedPvP(player)) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-already-forced",
                    "&7PvP is already &cforced on &7for you right now."));
            return;
        }
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        if (data.isPvpEnabled()) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-already-on",
                    "&7Your PvP is already &aenabled&7."));
            return;
        }
        data.setPvpEnabled(true);
        String msg = ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-enabled",
                "&a&l⚔ PvP has been enabled!");
        MessageUtil.send(player, msg);
        MessageUtil.sendActionBar(player, msg);
        SoundUtil.playConfigured(player, plugin.getConfig(), "toggle-on");
    }

    private void toggleOff(Player player) {
        // prevent toggling off while forced
        if (plugin.getPvPManager().isForcedPvP(player)) {
            if (plugin.getZoneManager().isInForcedPvPZone(player.getLocation())) {
                MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-forced-zone",
                        "&4&l⚠ &cYou're in a &4forced PvP zone&c! You can't disable PvP here."));
            } else {
                PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
                MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-forced-playtime",
                        "&4&l⚠ &cForced PvP active! &f%time% &cremaining.")
                        .replace("%time%", MessageUtil.formatTime(data.getPvpDebtSeconds())));
            }
            return;
        }

        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        if (!data.isPvpEnabled()) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-already-off",
                    "&7Your PvP is already &cdisabled&7."));
            return;
        }
        // combat tag: can't disable PvP right after being in a fight
        if (plugin.getPvPManager().isInCombat(player)) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.in-combat",
                    "&c&l⚔ &cYou are in combat! You can't disable PvP for &f%time%&c.")
                    .replace("%time%", MessageUtil.formatTime(plugin.getPvPManager().getCombatRemainingSeconds(player))));
            return;
        }
        data.setPvpEnabled(false);
        String msg = ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-disabled",
                "&c⚔ PvP has been disabled.");
        MessageUtil.send(player, msg);
        MessageUtil.sendActionBar(player, msg);
        SoundUtil.playConfigured(player, plugin.getConfig(), "toggle-off");
    }

    private void showStatus(Player player) {
        PlayerData data    = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        boolean effective  = plugin.getPvPManager().isEffectivePvPEnabled(player);
        boolean forced     = plugin.getPvPManager().isForcedPvP(player);

        MessageUtil.send(player, "&6&l══════ PvP Status ══════");
        MessageUtil.send(player, "&7PvP: " + (effective ? "&a✓ Enabled" : "&c✗ Disabled"));
        MessageUtil.send(player, "&7Manual toggle: " + (data.isPvpEnabled() ? "&aOn" : "&cOff"));

        if (forced) {
            MessageUtil.send(player, "&7Forced: &c&lYes");
            if (plugin.getZoneManager().isInForcedPvPZone(player.getLocation())) {
                MessageUtil.send(player, "&7  Reason: &eForced PvP Zone");
            }
            if (data.getPvpDebtSeconds() > 0) {
                MessageUtil.send(player, "&7  Playtime debt: &f" + MessageUtil.formatTime(data.getPvpDebtSeconds()));
            }
        }

        if (plugin.getPvPManager().isInCombat(player)) {
            MessageUtil.send(player, "&7In combat: &cYes &7(" + MessageUtil.formatTime(
                    plugin.getPvPManager().getCombatRemainingSeconds(player)) + " left)");
        } else if (!forced && !player.hasPermission("pvptoggle.bypass")) {
            // show how long until the next playtime cycle forces PvP
            // counted from the next unprocessed milestone so a changed cycle length stays correct
            long cycle = plugin.getPlaytimeManager().getCycleSeconds();
            if (cycle > 0) {
                long remaining = Math.max(0,
                        (data.getProcessedCycles() + 1L) * cycle - data.getTotalPlaytimeSeconds());
                MessageUtil.send(player, "&7Next forced PvP in: &f" + MessageUtil.formatTime(remaining));
            }
        }

        MessageUtil.send(player, "&7Total playtime: &f" + MessageUtil.formatTime(data.getTotalPlaytimeSeconds()));
        MessageUtil.send(player, "&7Scoreboard: " + (data.isScoreboardEnabled() ? "&aOn" : "&cOff")
                + " &7(menu: " + (plugin.getConfig().getBoolean("gui.enabled", true) ? "&a/pvp menu" : "&cdisabled") + "&7)");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("pvptoggle.use")) return Collections.emptyList();
        if (args.length == 1) {
            return Stream.of("on", "off", "toggle", "status", "menu", "board")
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return Collections.emptyList();
    }
}
