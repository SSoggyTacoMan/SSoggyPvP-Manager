package org.SSoggy.SSoggyPvP.command;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.CommandUtil;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.StatusLines;
import org.SSoggy.SSoggyPvP.util.TimeUtil;
import org.SSoggy.SSoggyPvP.util.ZoneWand;

public class PvPAdminCommand implements TabExecutor {

    private static final String PERMISSION = "pvptoggle.admin";
    private static final String ZONE_USAGE = "&cUsage: /pvpadmin zone <create|delete|list|info> [name]";
    private static final String PLAYER_USAGE = "&cUsage: /pvpadmin player <name> <info|reset|setdebt|setpvp>";

    private final PvPTogglePlugin plugin;

    public PvPAdminCommand(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.no-permission"));
            return true;
        }
        switch (args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT)) {
            case "wand" -> giveWand(sender);
            case "zone" -> handleZone(sender, args);
            case "player" -> handlePlayer(sender, args);
            case "reload" -> {
                plugin.reloadPluginConfig();
                MessageUtil.send(sender, "&aReloaded config.yml and zones.yml.");
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void giveWand(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.players-only"));
            return;
        }
        if (player.getInventory().addItem(ZoneWand.create(plugin)).isEmpty()) {
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.wand-received"));
        } else {
            MessageUtil.send(player, "&cYour inventory is full.");
        }
    }

    private void handleZone(CommandSender sender, String[] args) {
        String action = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            listZones(sender);
            return;
        }
        if (args.length < 3) {
            MessageUtil.send(sender, ZONE_USAGE);
            return;
        }
        switch (action) {
            case "create" -> createZone(sender, args[2]);
            case "delete" -> deleteZone(sender, args[2]);
            case "info" -> showZone(sender, args[2]);
            default -> MessageUtil.send(sender, ZONE_USAGE);
        }
    }

    private void createZone(CommandSender sender, String name) {
        ZoneManager zones = plugin.getZoneManager();
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.players-only"));
        } else if (!ZoneManager.isValidZoneName(name)) {
            MessageUtil.send(player, "&cInvalid zone name. Use 1-32 letters, digits, '-' or '_'.");
        } else if (zones.getZone(name) != null) {
            MessageUtil.send(player, "&cA zone named '&f" + name + "&c' already exists.");
        } else if (zones.createZone(name, player.getUniqueId())) {
            MessageUtil.send(player, "&aCreated zone '&f" + name + "&a' &7(" + size(zones.getZone(name)) + " blocks)");
        } else {
            MessageUtil.send(player, "&cSelect two corners in the same world with /pvpadmin wand first.");
        }
    }

    private void deleteZone(CommandSender sender, String name) {
        MessageUtil.send(sender, plugin.getZoneManager().deleteZone(name)
                ? "&aDeleted zone '&f" + name + "&a'."
                : "&cThere is no zone named '&f" + name + "&c'.");
    }

    private void listZones(CommandSender sender) {
        Collection<PvPZone> zones = plugin.getZoneManager().getZones();
        if (zones.isEmpty()) {
            MessageUtil.send(sender, "&7There are no PvP zones yet.");
            return;
        }
        MessageUtil.send(sender, "&6&lPvP zones (" + zones.size() + ")");
        for (PvPZone zone : zones) {
            MessageUtil.send(sender, "&7- &f" + zone.getName() + " &7(" + zone.getWorldName() + ")");
        }
    }

    private void showZone(CommandSender sender, String name) {
        PvPZone zone = plugin.getZoneManager().getZone(name);
        if (zone == null) {
            MessageUtil.send(sender, "&cThere is no zone named '&f" + name + "&c'.");
            return;
        }
        MessageUtil.send(sender, "&6&lZone " + zone.getName());
        MessageUtil.send(sender, "&7World: &f" + zone.getWorldName());
        MessageUtil.send(sender, "&7From: &f" + zone.getX1() + ", " + zone.getY1() + ", " + zone.getZ1());
        MessageUtil.send(sender, "&7To: &f" + zone.getX2() + ", " + zone.getY2() + ", " + zone.getZ2());
        MessageUtil.send(sender, "&7Size: &f" + size(zone) + " blocks");
    }

    private static String size(PvPZone zone) {
        return (zone.getX2() - zone.getX1() + 1) + " x " + (zone.getY2() - zone.getY1() + 1)
                + " x " + (zone.getZ2() - zone.getZ1() + 1);
    }

    private void handlePlayer(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, PLAYER_USAGE);
            return;
        }
        OfflinePlayer target = findPlayer(args[1]);
        if (target == null) {
            MessageUtil.send(sender, "&c'&f" + args[1] + "&c' has never joined this server.");
            return;
        }
        switch (args[2].toLowerCase(Locale.ROOT)) {
            case "info" -> showPlayer(sender, target);
            case "reset" -> {
                plugin.getPvPManager().resetPlayerData(target.getUniqueId());
                plugin.getPvPManager().requestSave();
                MessageUtil.send(sender, "&aReset all PvP data of &f" + target.getName() + "&a.");
            }
            case "setdebt" -> setDebt(sender, target, args.length > 3 ? args[3] : null);
            case "setpvp" -> setPvp(sender, target, args.length > 3 ? args[3].toLowerCase(Locale.ROOT) : "");
            default -> MessageUtil.send(sender, PLAYER_USAGE);
        }
    }

    /** Looks only at players this server knows. Bukkit.getOfflinePlayer(name) can block on a web request. */
    private static OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            if (name.equalsIgnoreCase(offline.getName())) return offline;
        }
        return null;
    }

    private void showPlayer(CommandSender sender, OfflinePlayer target) {
        PlayerData data = plugin.getPvPManager().getPlayerData(target.getUniqueId());
        MessageUtil.send(sender, "&6&lPlayer " + target.getName());
        MessageUtil.send(sender, "&7PvP toggle: " + StatusLines.onOff(plugin.getConfig(), data.isPvpEnabled()));
        MessageUtil.send(sender, "&7Forced PvP debt: &f" + MessageUtil.formatTime(data.getPvpDebtSeconds()));
        MessageUtil.send(sender, "&7Playtime: &f" + MessageUtil.formatTime(data.getTotalPlaytimeSeconds()));
        MessageUtil.send(sender, "&7Finished cycles: &f" + data.getProcessedCycles());
        MessageUtil.send(sender, "&7Sidebar: " + StatusLines.onOff(plugin.getConfig(), data.isScoreboardEnabled()));
    }

    private void setDebt(CommandSender sender, OfflinePlayer target, String duration) {
        long seconds = TimeUtil.parseDuration(duration);
        if (seconds < 0) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> setdebt <duration>");
            MessageUtil.send(sender, "&7Durations look like &f300&7, &f20m &7or &f1h30m&7. Use &f0 &7to clear.");
            return;
        }
        plugin.getPvPManager().getPlayerData(target.getUniqueId()).setPvpDebtSeconds(seconds);
        plugin.getPvPManager().requestSave();
        MessageUtil.send(sender, "&aSet the forced PvP debt of &f" + target.getName() + " &ato &f"
                + MessageUtil.formatTime(seconds) + "&a.");
        if (seconds > 0 && target instanceof Player online && !plugin.getPlaytimeManager().appliesTo(online)) {
            MessageUtil.send(sender, "&eIt has no effect right now: the player has pvptoggle.bypass,"
                    + " is in a disabled world, or playtime debt is turned off.");
        }
    }

    private void setPvp(CommandSender sender, OfflinePlayer target, String state) {
        if (!state.equals("on") && !state.equals("off")) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> setpvp <on|off>");
            return;
        }
        boolean enabled = state.equals("on");
        plugin.getPvPManager().getPlayerData(target.getUniqueId()).setPvpEnabled(enabled);
        plugin.getPvPManager().requestSave();
        MessageUtil.send(sender, "&aSet the PvP toggle of &f" + target.getName() + " &ato "
                + StatusLines.onOff(plugin.getConfig(), enabled) + "&a.");
    }

    private void sendHelp(CommandSender sender) {
        MessageUtil.send(sender, "&6&lSSoggyPvP admin commands");
        MessageUtil.send(sender, "&e/pvpadmin wand &7- get the zone selection wand");
        MessageUtil.send(sender, "&e/pvpadmin zone create <name> &7- turn the selection into a zone");
        MessageUtil.send(sender, "&e/pvpadmin zone delete <name> &7- delete a zone");
        MessageUtil.send(sender, "&e/pvpadmin zone list &7- list all zones");
        MessageUtil.send(sender, "&e/pvpadmin zone info <name> &7- show a zone's world, corners and size");
        MessageUtil.send(sender, "&e/pvpadmin player <name> info &7- show a player's data");
        MessageUtil.send(sender, "&e/pvpadmin player <name> reset &7- reset a player's data");
        MessageUtil.send(sender, "&e/pvpadmin player <name> setdebt <duration> &7- set forced PvP debt (300, 20m, 1h30m)");
        MessageUtil.send(sender, "&e/pvpadmin player <name> setpvp <on|off> &7- set a player's toggle");
        MessageUtil.send(sender, "&e/pvpadmin reload &7- reload config.yml and zones.yml");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) return List.of();
        return CommandUtil.complete(args[args.length - 1], options(args));
    }

    private Collection<String> options(String[] args) {
        if (args.length == 1) return List.of("wand", "zone", "player", "reload");
        boolean zone = args[0].equalsIgnoreCase("zone");
        boolean player = args[0].equalsIgnoreCase("player");
        if (args.length == 2 && zone) return List.of("create", "delete", "list", "info");
        if (args.length == 2 && player) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && zone && (args[1].equalsIgnoreCase("delete") || args[1].equalsIgnoreCase("info"))) {
            return plugin.getZoneManager().getZoneNames();
        }
        if (args.length == 3 && player) return List.of("info", "reset", "setdebt", "setpvp");
        if (args.length == 4 && player && args[2].equalsIgnoreCase("setdebt")) {
            return List.of("0", "5m", "20m", "1h", "1h30m");
        }
        if (args.length == 4 && player && args[2].equalsIgnoreCase("setpvp")) return List.of("on", "off");
        return List.of();
    }
}
