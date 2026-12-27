package org.SSoggy.SSoggyPvP.command;

import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.CommandUtil;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.SoundUtil;
import org.SSoggy.SSoggyPvP.util.StatusLines;

public class PvPCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of("on", "off", "toggle", "status", "menu", "board");

    private final PvPTogglePlugin plugin;

    public PvPCommand(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "messages.players-only");
            return true;
        }
        switch (args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT)) {
            case "on" -> turnOn(player);
            case "off" -> turnOff(player);
            case "toggle" -> toggle(player);
            case "status" -> showStatus(player);
            case "menu", "gui" -> openMenu(player);
            case "board" -> toggleBoard(player);
            default -> MessageUtil.send(player, "&cUsage: /" + label + " <" + String.join("|", SUBCOMMANDS) + ">");
        }
        return true;
    }

    public void toggle(Player player) {
        if (plugin.getPvPManager().getPlayerData(player.getUniqueId()).isPvpEnabled()) {
            turnOff(player);
        } else {
            turnOn(player);
        }
    }

    private void turnOn(Player player) {
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        if (plugin.getPvPManager().isForcedPvP(player)) {
            send(player, "messages.pvp-already-forced");
        } else if (data.isPvpEnabled()) {
            send(player, "messages.pvp-already-on");
        } else {
            setPvp(player, data, true);
        }
    }

    private void turnOff(Player player) {
        PvPManager pvp = plugin.getPvPManager();
        PlayerData data = pvp.getPlayerData(player.getUniqueId());
        if (pvp.isForcedByZone(player)) {
            send(player, "messages.pvp-forced-zone");
        } else if (pvp.isForcedByDebt(player)) {
            send(player, "messages.pvp-forced-playtime", "%time%", MessageUtil.formatTime(data.getPvpDebtSeconds()));
        } else if (!data.isPvpEnabled()) {
            send(player, "messages.pvp-already-off");
        } else if (pvp.isInCombat(player)) {
            send(player, "messages.in-combat", "%time%", MessageUtil.formatTime(pvp.getCombatRemainingSeconds(player)));
        } else {
            setPvp(player, data, false);
        }
    }

    private void setPvp(Player player, PlayerData data, boolean enabled) {
        data.setPvpEnabled(enabled);
        String key = enabled ? "messages.pvp-enabled" : "messages.pvp-disabled";
        send(player, key);
        MessageUtil.sendActionBar(player, ConfigUtil.getMessage(plugin.getConfig(), key));
        SoundUtil.playConfigured(player, plugin.getConfig(), enabled ? "toggle-on" : "toggle-off");
    }

    private void showStatus(Player player) {
        send(player, "status.header");
        StatusLines.build(plugin, player).forEach(player::sendMessage);
    }

    private void openMenu(Player player) {
        if (!plugin.getConfig().getBoolean("gui.enabled")) {
            send(player, "messages.gui-disabled");
            return;
        }
        SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
        PvPMenu.open(plugin, player);
    }

    private void toggleBoard(Player player) {
        if (!plugin.getScoreboardManager().isEnabled()) {
            send(player, "messages.board-unavailable");
            return;
        }
        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        data.setScoreboardEnabled(!data.isScoreboardEnabled());
        plugin.getScoreboardManager().updatePlayer(player);
        send(player, data.isScoreboardEnabled() ? "messages.board-on" : "messages.board-off");
        SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
    }

    private void send(CommandSender receiver, String key, String... placeholders) {
        MessageUtil.send(receiver, ConfigUtil.getMessage(plugin.getConfig(), key, placeholders));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return args.length == 1 ? CommandUtil.complete(args[0], SUBCOMMANDS) : List.of();
    }
}
