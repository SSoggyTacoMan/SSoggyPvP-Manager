package org.SSoggy.SSoggyPvP.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.CommandUtil;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.TimeUtil;

// /pvpadmin wand | zone create/delete/list/info | player <name> info/reset/setdebt | reload
public class PvPAdminCommand implements TabExecutor {

    private static final String PLAYERS_ONLY = "&cOnly players can use this.";
    private static final String SUB_PLAYER = "player";
    private static final String SUB_DELETE = "delete";

    private final PvPTogglePlugin plugin;

    public PvPAdminCommand(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("pvptoggle.admin")) {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.no-permission",
                    "&4&l✘ &cYou don't have permission to do that!"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand"     -> handleWand(sender);
            case "zone"     -> handleZone(sender, args);
            case SUB_PLAYER -> handlePlayer(sender, args);
            case "reload"   -> handleReload(sender);
            default         -> sendHelp(sender);
        }
        return true;
    }

    private void handleWand(CommandSender sender) {
        Player player = CommandUtil.requirePlayer(sender, PLAYERS_ONLY);
        if (player == null) return;

        Material wandMat = ConfigUtil.getWandMaterial(plugin.getConfig());
        String wandName = ChatColor.translateAlternateColorCodes('&',
                ConfigUtil.getMessage(plugin.getConfig(), "zone-wand-name", "&ePvP Zone Selector"));

        ItemStack wand = new ItemStack(wandMat);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(wandName);
            meta.setLore(Arrays.asList(
                    ChatColor.GRAY + "Left click: Set position 1",
                    ChatColor.GRAY + "Right click: Set position 2"
            ));
            wand.setItemMeta(meta);
        }
        player.getInventory().addItem(wand);
        MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.wand-received",
                "&eYou received the zone selection wand!"));
    }

    private void handleZone(CommandSender sender, String[] args) {
        if (args.length < 2) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin zone <create|delete|list|info> [name]");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "create"    -> zoneCreate(sender, args);
            case SUB_DELETE  -> zoneDelete(sender, args);
            case "list"      -> zoneList(sender);
            case "info"      -> zoneInfo(sender, args);
            default -> MessageUtil.send(sender, "&cUsage: /pvpadmin zone <create|delete|list|info> [name]");
        }
    }

    private void zoneCreate(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin zone create <name>");
            return;
        }
        Player player = CommandUtil.requirePlayer(sender, PLAYERS_ONLY);
        if (player == null) return;
        String name = args[2];
        if (!ZoneManager.isValidZoneName(name)) {
            MessageUtil.send(player, "&cInvalid zone name '&f" + name + "&c'. Use 1-32 letters, digits, '-' or '_'.");
            return;
        }
        if (plugin.getZoneManager().getZone(name) != null) {
            MessageUtil.send(player, "&cA zone named '&f" + name + "&c' already exists.");
            return;
        }
        if (plugin.getZoneManager().createZone(name, player.getUniqueId())) {
            PvPZone zone = plugin.getZoneManager().getZone(name);
            int sizeX = zone.getX2() - zone.getX1() + 1;
            int sizeY = zone.getY2() - zone.getY1() + 1;
            int sizeZ = zone.getZ2() - zone.getZ1() + 1;
            MessageUtil.send(player, "&aZone '&f" + name + "&a' created successfully! &7(" + sizeX + " × " + sizeY + " × " + sizeZ + " blocks)");
        } else {
            MessageUtil.send(player,
                    "&cFailed to create zone. Make sure you selected both positions in the same world.");
        }
    }

    private void zoneDelete(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin zone delete <name>");
            return;
        }
        if (plugin.getZoneManager().deleteZone(args[2])) {
            MessageUtil.send(sender, "&aZone '&f" + MessageUtil.sanitizePlaceholderValue(args[2]) + "&a' deleted.");
        } else {
            MessageUtil.send(sender, "&cZone '&f" + MessageUtil.sanitizePlaceholderValue(args[2]) + "&c' not found.");
        }
    }

    private void zoneList(CommandSender sender) {
        Collection<PvPZone> zones = plugin.getZoneManager().getZones();
        if (zones.isEmpty()) {
            MessageUtil.send(sender, "&7No PvP zones defined.");
            return;
        }
        MessageUtil.send(sender, "&6&l══════ PvP Zones (" + zones.size() + ") ══════");
        for (PvPZone zone : zones) {
            MessageUtil.send(sender, "&7 • &f" + zone.getName() + " &7(" + zone.getWorldName() + ")");
        }
    }

    private void zoneInfo(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin zone info <name>");
            return;
        }
        PvPZone zone = plugin.getZoneManager().getZone(args[2]);
        if (zone == null) {
            MessageUtil.send(sender, "&cZone '&f" + MessageUtil.sanitizePlaceholderValue(args[2]) + "&c' not found.");
            return;
        }
        int sizeX = zone.getX2() - zone.getX1() + 1;
        int sizeY = zone.getY2() - zone.getY1() + 1;
        int sizeZ = zone.getZ2() - zone.getZ1() + 1;
        MessageUtil.send(sender, "&6&l══════ Zone: " + zone.getName() + " ══════");
        MessageUtil.send(sender, "&7World: &f" + zone.getWorldName());
        MessageUtil.send(sender, "&7Corner 1: &f(" + zone.getX1() + ", " + zone.getY1() + ", " + zone.getZ1() + ")");
        MessageUtil.send(sender, "&7Corner 2: &f(" + zone.getX2() + ", " + zone.getY2() + ", " + zone.getZ2() + ")");
        MessageUtil.send(sender, "&7Size: &f" + sizeX + " × " + sizeY + " × " + sizeZ + " &7blocks");
    }


    private OfflinePlayer getOfflinePlayerExact(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            if (offline.getName() != null && offline.getName().equalsIgnoreCase(name)) {
                return offline;
            }
        }
        return null;
    }

    private void handlePlayer(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> <info|reset|setdebt|setpvp>");
            return;
        }

        String playerName = args[1];
        OfflinePlayer target = getOfflinePlayerExact(playerName);
        if (target == null) {
            MessageUtil.send(sender, "&cPlayer '&f"
                    + MessageUtil.sanitizePlaceholderValue(playerName) + "&c' has never joined this server.");
            return;
        }

        UUID uuid = target.getUniqueId();
        PlayerData data = plugin.getPvPManager().getPlayerData(uuid);
        String safePlayerName = MessageUtil.sanitizePlaceholderValue(
                target.getName() != null ? target.getName() : playerName);

        switch (args[2].toLowerCase()) {
            case "info" -> {
                MessageUtil.send(sender, "&6&l══════ Player: " + safePlayerName + " ══════");
                MessageUtil.send(sender, "&7PvP toggle: " + (data.isPvpEnabled() ? "&aOn" : "&cOff"));
                MessageUtil.send(sender, "&7Total playtime: &f" + MessageUtil.formatTime(data.getTotalPlaytimeSeconds()));
                MessageUtil.send(sender, "&7Processed cycles: &f" + data.getProcessedCycles());
                MessageUtil.send(sender, "&7PvP debt: &f" + MessageUtil.formatTime(data.getPvpDebtSeconds()));
                MessageUtil.send(sender, "&7Scoreboard: " + (data.isScoreboardEnabled() ? "&aOn" : "&cOff"));
            }
            case "reset" -> {
                plugin.getPvPManager().resetPlayerData(uuid);
                MessageUtil.send(sender, "&aAll data for '&f" + safePlayerName + "&a' has been reset.");
            }
            case "setpvp" -> {
                if (args.length < 4
                        || !(args[3].equalsIgnoreCase("on") || args[3].equalsIgnoreCase("off"))) {
                    MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> setpvp <on|off>");
                    return;
                }
                boolean enabled = args[3].equalsIgnoreCase("on");
                data.setPvpEnabled(enabled);
                MessageUtil.send(sender, "&aPvP toggle for '&f" + safePlayerName + "&a' set to "
                        + (enabled ? "&aOn" : "&cOff"));
            }
            case "setdebt" -> {
                if (args.length < 4) {
                    MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> setdebt <duration>");
                    MessageUtil.send(sender, "&7Example durations: &f300 &7(seconds), &f20m&7, &f1h30m");
                    return;
                }
                long seconds = TimeUtil.parseDuration(args[3]);
                if (seconds < 0) {
                    MessageUtil.send(sender, "&cInvalid duration: &f" + MessageUtil.sanitizePlaceholderValue(args[3])
                            + " &7(use seconds, e.g. &f300&7, or &fs/m/h/d &7suffixes like &f20m &7or &f1h30m&7)");
                    return;
                }
                data.setPvpDebtSeconds(seconds);
                MessageUtil.send(sender,
                        "&aPvP debt for '&f" + safePlayerName + "&a' set to &f"
                                + MessageUtil.formatTime(data.getPvpDebtSeconds()));
            }
            default -> MessageUtil.send(sender, "&cUsage: /pvpadmin player <name> <info|reset|setdebt|setpvp>");
        }
    }

    private void handleReload(CommandSender sender) {
        boolean started = plugin.reloadPluginConfigAsync(success -> {
            if (success) {
                MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.reload-success",
                        "&aConfiguration reloaded!"));
            } else {
                MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.reload-failed",
                        "&cConfiguration reload failed; check console for details."));
            }
        });
        if (started) {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.reload-started",
                    "&7Reloading configuration..."));
        } else {
            MessageUtil.send(sender, ConfigUtil.getMessage(plugin.getConfig(), "messages.reload-busy",
                    "&eA configuration reload is already in progress."));
        }
    }

    private void sendHelp(CommandSender sender) {
        MessageUtil.send(sender, "&6&l══════ SSoggyPvP Admin ══════");
        MessageUtil.send(sender, "&e/pvpadmin wand &7— get zone selection wand");
        MessageUtil.send(sender, "&e/pvpadmin zone create <name> &7— create a zone");
        MessageUtil.send(sender, "&e/pvpadmin zone delete <name> &7— delete a zone");
        MessageUtil.send(sender, "&e/pvpadmin zone list &7— list all zones");
        MessageUtil.send(sender, "&e/pvpadmin zone info <name> &7— zone details");
        MessageUtil.send(sender, "&e/pvpadmin player <name> info &7— player info");
        MessageUtil.send(sender, "&e/pvpadmin player <name> reset &7— reset player data");
        MessageUtil.send(sender, "&e/pvpadmin player <name> setdebt <duration> &7— set PvP debt (e.g. 300, 20m, 1h)");
        MessageUtil.send(sender, "&e/pvpadmin player <name> setpvp <on|off> &7— set a player's PvP toggle");
        MessageUtil.send(sender, "&e/pvpadmin reload &7— reload config");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("pvptoggle.admin")) return List.of();
        List<String> completions = new ArrayList<>();

        switch (args.length) {
            case 1 -> completions.addAll(Arrays.asList("wand", "zone", SUB_PLAYER, "reload"));
            case 2 -> {
                if (args[0].equalsIgnoreCase("zone")) {
                    completions.addAll(Arrays.asList("create", SUB_DELETE, "list", "info"));
                } else if (args[0].equalsIgnoreCase(SUB_PLAYER)) {
                    Bukkit.getOnlinePlayers().forEach(p -> completions.add(p.getName()));
                }
            }
            case 3 -> {
                if (args[0].equalsIgnoreCase("zone")
                        && (args[1].equalsIgnoreCase(SUB_DELETE) || args[1].equalsIgnoreCase("info"))) {
                    completions.addAll(plugin.getZoneManager().getZoneNames());
                } else if (args[0].equalsIgnoreCase(SUB_PLAYER)) {
                    completions.addAll(Arrays.asList("info", "reset", "setdebt", "setpvp"));
                }
            }
            case 4 -> {
                if (args[0].equalsIgnoreCase(SUB_PLAYER)) {
                    if (args[2].equalsIgnoreCase("setdebt")) {
                        completions.addAll(Arrays.asList("0", "300", "600", "1200", "20m", "1h", "1h30m"));
                    } else if (args[2].equalsIgnoreCase("setpvp")) {
                        completions.addAll(Arrays.asList("on", "off"));
                    }
                }
            }
        }

        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(s -> s.toLowerCase().startsWith(last))
                .toList();
    }
}
