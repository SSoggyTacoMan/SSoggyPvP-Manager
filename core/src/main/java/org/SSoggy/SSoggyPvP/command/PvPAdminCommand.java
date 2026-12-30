package org.SSoggy.SSoggyPvP.command;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.manager.EventManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;
import org.SSoggy.SSoggyPvP.util.TimeUtil;

/** {@code /pvpadmin} */
public final class PvPAdminCommand {

    private static final String FULL_HEIGHT = "full-height";
    private static final String CREATE_USAGE = "§cUsage: /pvpadmin zone create <name> [pvp|safe] [" + FULL_HEIGHT + "]";
    private static final String ZONE_USAGE = "§cUsage: /pvpadmin zone <create|delete|type|list|info>";
    private static final String PLAYER_USAGE = "§cUsage: /pvpadmin player <name> <info|reset|setdebt|setpvp>";
    private static final String EVENT_USAGE = "§cUsage: /pvpadmin event <pvp|truce|stop> [duration]";
    private static final int LOG_LINES = 10;
    private static final int MAX_LOG_LINES = 100;

    private final PvPCore core;

    public PvPAdminCommand(PvPCore core) {
        this.core = core;
    }

    public void run(CommandSource source, String[] args) {
        if (!source.hasPermission(PvPCore.ADMIN_PERMISSION)) {
            core.message(source, "no-permission");
            return;
        }
        switch (args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT)) {
            case "wand" -> giveWand(source);
            case "zone" -> handleZone(source, args);
            case "player" -> handlePlayer(source, args);
            case "event" -> handleEvent(source, args);
            case "log" -> showLog(source, args);
            case "reload" -> {
                boolean done = core.reload();
                if (done) log(source, args);
                source.send(done ? "§aReloaded config.yml and zones.yml."
                        : "§cconfig.yml has a mistake, so nothing was reloaded. The console shows where.");
            }
            default -> sendHelp(source);
        }
    }

    private void log(CommandSource source, String[] args) {
        core.adminLog().add(source.name(), String.join(" ", args));
    }

    private void giveWand(CommandSource source) {
        if (!(source instanceof PvPPlayer player)) core.message(source, "players-only");
        else if (player.giveWand()) core.message(player, "wand-received");
        else player.send("§cYour inventory is full.");
    }

    private void handleZone(CommandSource source, String[] args) {
        String action = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            listZones(source);
            return;
        }
        if (args.length < 3) {
            source.send(action.equals("create") ? CREATE_USAGE : ZONE_USAGE);
            return;
        }
        String name = args[2];
        PvPZone zone = core.zones().get(name);
        if (action.equals("create")) {
            createZone(source, args);
        } else if (zone == null && List.of("delete", "type", "info").contains(action)) {
            source.send("§cThere is no zone named '§f" + name + "§c'.");
        } else {
            switch (action) {
                case "delete" -> {
                    core.zones().delete(name);
                    log(source, args);
                    source.send("§aDeleted zone '§f" + zone.name() + "§a'.");
                }
                case "type" -> setZoneType(source, zone, args);
                case "info" -> showZone(source, zone);
                default -> source.send(ZONE_USAGE);
            }
        }
    }

    private void createZone(CommandSource source, String[] args) {
        String name = args[2];
        PvPZone.Type type = PvPZone.Type.PVP;
        boolean fullHeight = false;
        for (String option : Arrays.copyOfRange(args, 3, args.length)) {
            switch (option.toLowerCase(Locale.ROOT)) {
                case "pvp" -> type = PvPZone.Type.PVP;
                case "safe" -> type = PvPZone.Type.SAFE;
                case FULL_HEIGHT -> fullHeight = true;
                default -> {
                    source.send(CREATE_USAGE);
                    return;
                }
            }
        }
        if (!(source instanceof PvPPlayer player)) {
            core.message(source, "players-only");
        } else if (!ZoneManager.isValidName(name)) {
            player.send("§cInvalid zone name. Use 1-32 letters, digits, '-' or '_'.");
        } else if (core.zones().get(name) != null) {
            player.send("§cA zone named '§f" + name + "§c' already exists.");
        } else {
            PvPZone zone = core.zones().create(name, type, fullHeight, player.id());
            if (zone == null) {
                player.send("§cSelect two corners in the same world with /pvpadmin wand first.");
                return;
            }
            log(source, args);
            player.send("§aCreated " + typeName(zone) + " '§f" + zone.name() + "§a' §7(" + size(zone) + " blocks)");
            if (zone.height() < 3) {
                player.send("§eIt is only " + zone.height() + " block(s) high. To cover everything from bedrock to the sky,"
                        + " delete it and add '" + FULL_HEIGHT + "' when you create it again.");
            }
        }
    }

    private void setZoneType(CommandSource source, PvPZone zone, String[] args) {
        String type = args.length > 3 ? args[3].toLowerCase(Locale.ROOT) : "";
        if (!type.equals("pvp") && !type.equals("safe")) {
            source.send("§cUsage: /pvpadmin zone type <name> <pvp|safe>");
            return;
        }
        PvPZone changed = zone.withType(type.equals("safe") ? PvPZone.Type.SAFE : PvPZone.Type.PVP);
        core.zones().put(changed);
        log(source, args);
        source.send("§a'§f" + zone.name() + "§a' is now a " + typeName(changed) + ".");
    }

    private void listZones(CommandSource source) {
        List<PvPZone> zones = core.zones().all();
        if (zones.isEmpty()) {
            source.send("§7There are no zones yet.");
            return;
        }
        source.send("§6§lZones (" + zones.size() + ")");
        for (PvPZone zone : zones) {
            source.send("§7- §f" + zone.name() + " §7(" + typeName(zone) + ", " + zone.world() + ")");
        }
    }

    private void showZone(CommandSource source, PvPZone zone) {
        source.send("§6§lZone " + zone.name());
        source.send("§7Type: §f" + typeName(zone));
        source.send("§7World: §f" + zone.world());
        source.send("§7From: §f" + zone.x1() + ", " + zone.y1() + ", " + zone.z1());
        source.send("§7To: §f" + zone.x2() + ", " + zone.y2() + ", " + zone.z2());
        source.send("§7Size: §f" + size(zone) + " blocks");
    }

    private static String typeName(PvPZone zone) {
        return zone.type() == PvPZone.Type.SAFE ? "safe zone" : "PvP zone";
    }

    private static String size(PvPZone zone) {
        return zone.width() + " x " + zone.height() + " x " + zone.depth();
    }

    private void handlePlayer(CommandSource source, String[] args) {
        if (args.length < 3) {
            source.send(PLAYER_USAGE);
            return;
        }
        UUID id = Players.find(core, args[1]);
        if (id == null) {
            core.message(source, "unknown-player", "%player%", args[1]);
            return;
        }
        String name = Players.name(core, id, args[1]);
        String value = args.length > 3 ? args[3].toLowerCase(Locale.ROOT) : "";
        switch (args[2].toLowerCase(Locale.ROOT)) {
            case "info" -> showPlayer(source, id, name);
            case "reset" -> {
                core.players().reset(id);
                core.combat().clear(id);
                core.rules().clear(id);
                PvPPlayer online = core.onlineById().get(id);
                if (online != null) core.updateSidebar(online);
                core.requestSave();
                log(source, args);
                source.send("§aReset all PvP data of §f" + name + "§a.");
            }
            case "setdebt" -> setDebt(source, id, name, value, args);
            case "setpvp" -> setPvp(source, id, name, value, args);
            default -> source.send(PLAYER_USAGE);
        }
    }

    private void showPlayer(CommandSource source, UUID id, String name) {
        PlayerData existing = core.players().peek(id);
        PlayerData data = existing != null ? existing : core.players().defaults();
        source.send("§6§lPlayer " + name);
        source.send("§7PvP toggle: " + core.status().onOff(data.isPvpEnabled()));
        source.send("§7Forced PvP debt: §f" + Text.time(data.getPvpDebtSeconds()));
        source.send("§7Playtime: §f" + Text.time(data.getTotalPlaytimeSeconds()));
        source.send("§7Finished cycles: §f" + data.getProcessedCycles());
        source.send("§7Kills / deaths: §f" + data.getKills() + " / " + data.getDeaths());
        source.send("§7Sidebar: " + core.status().onOff(data.isScoreboardEnabled()));
    }

    private void setDebt(CommandSource source, UUID id, String name, String duration, String[] args) {
        long seconds = TimeUtil.parseDuration(duration);
        if (seconds < 0) {
            source.send("§cUsage: /pvpadmin player <name> setdebt <duration>");
            source.send("§7Durations look like §f300§7, §f20m §7or §f1h30m§7. Use §f0 §7to clear.");
            return;
        }
        core.players().get(id).setPvpDebtSeconds(seconds);
        core.requestSave();
        log(source, args);
        source.send("§aSet the forced PvP debt of §f" + name + " §ato §f" + Text.time(seconds) + "§a.");
        PvPPlayer online = core.onlineById().get(id);
        if (seconds > 0 && online != null && !core.playtime().appliesTo(online)) {
            source.send("§eIt has no effect right now: the player has " + PvPCore.BYPASS_PERMISSION
                    + ", is in a disabled world, or playtime debt is turned off.");
        }
    }

    private void setPvp(CommandSource source, UUID id, String name, String state, String[] args) {
        if (!state.equals("on") && !state.equals("off")) {
            source.send("§cUsage: /pvpadmin player <name> setpvp <on|off>");
            return;
        }
        core.players().get(id).setPvpEnabled(state.equals("on"));
        core.requestSave();
        log(source, args);
        source.send("§aSet the PvP toggle of §f" + name + " §ato " + core.status().onOff(state.equals("on")) + "§a.");
    }

    private void handleEvent(CommandSource source, String[] args) {
        String action = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (action.equals("stop")) {
            if (core.event().stop()) log(source, args);
            else source.send("§7There is no PvP event or truce right now.");
            return;
        }
        long seconds = args.length < 3 ? 0 : TimeUtil.parseDuration(args[2]);
        boolean validDuration = args.length < 3 || seconds > 0;
        if (!validDuration || (!action.equals("pvp") && !action.equals("truce"))) {
            source.send(EVENT_USAGE);
            return;
        }
        log(source, args);
        core.event().start(action.equals("pvp") ? EventManager.Mode.PVP : EventManager.Mode.TRUCE, seconds);
    }

    private void showLog(CommandSource source, String[] args) {
        int count = LOG_LINES;
        if (args.length >= 2) {
            if (!args[1].matches("\\d+")) {
                source.send("§cUsage: /pvpadmin log [lines]");
                return;
            }
            try {
                count = Math.min(Integer.parseInt(args[1]), MAX_LOG_LINES);
            } catch (NumberFormatException e) {
                count = MAX_LOG_LINES;
            }
            if (count < 1) {
                source.send("§cUsage: /pvpadmin log [lines]");
                return;
            }
        }
        List<String> lines = core.adminLog().last(count);
        if (lines.isEmpty()) source.send("§7No admin changes have been logged yet.");
        lines.forEach(line -> source.send("§7" + line));
    }

    private static void sendHelp(CommandSource source) {
        source.send("§6§lSSoggyPvP admin commands");
        source.send("§e/pvpadmin wand §7- get the zone selection wand");
        source.send("§e/pvpadmin zone create <name> [pvp|safe] [" + FULL_HEIGHT + "] §7- turn the selection into a zone");
        source.send("§e/pvpadmin zone type <name> <pvp|safe> §7- change what a zone does");
        source.send("§e/pvpadmin zone delete <name> §7- delete a zone");
        source.send("§e/pvpadmin zone list §7- list all zones");
        source.send("§e/pvpadmin zone info <name> §7- show a zone's world, corners and size");
        source.send("§e/pvpadmin event <pvp|truce> [duration] §7- turn PvP on or off for everyone");
        source.send("§e/pvpadmin event stop §7- end the event or truce");
        source.send("§e/pvpadmin player <name> info §7- show a player's data");
        source.send("§e/pvpadmin player <name> reset §7- reset a player's data");
        source.send("§e/pvpadmin player <name> setdebt <duration> §7- set forced PvP debt (300, 20m, 1h30m)");
        source.send("§e/pvpadmin player <name> setpvp <on|off> §7- set a player's toggle");
        source.send("§e/pvpadmin log [lines] §7- show the latest admin changes");
        source.send("§e/pvpadmin reload §7- reload config.yml and zones.yml");
    }

    public List<String> complete(CommandSource source, String[] args) {
        if (args.length == 0 || !source.hasPermission(PvPCore.ADMIN_PERMISSION)) return List.of();
        return Text.complete(args[args.length - 1], options(source, args));
    }

    private List<String> options(CommandSource source, String[] args) {
        if (args.length == 1) return List.of("wand", "zone", "player", "event", "log", "reload");
        String second = args[1].toLowerCase(Locale.ROOT);
        String third = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "zone" -> switch (args.length) {
                case 2 -> List.of("create", "delete", "type", "list", "info");
                case 3 -> List.of("delete", "type", "info").contains(second) ? core.zones().names() : List.of();
                case 4 -> second.equals("create") ? List.of("pvp", "safe", FULL_HEIGHT)
                        : second.equals("type") ? List.of("pvp", "safe") : List.of();
                case 5 -> {
                    if (!second.equals("create")) yield List.of();
                    String fourth = args[3].toLowerCase(Locale.ROOT);
                    yield switch (fourth) {
                        case "pvp", "safe" -> List.of(FULL_HEIGHT);
                        case FULL_HEIGHT -> List.of("pvp", "safe");
                        default -> List.of();
                    };
                }
                default -> List.of();
            };
            case "player" -> switch (args.length) {
                case 2 -> Players.visibleNames(core, source);
                case 3 -> List.of("info", "reset", "setdebt", "setpvp");
                case 4 -> third.equals("setdebt") ? List.of("0", "5m", "20m", "1h", "1h30m")
                        : third.equals("setpvp") ? List.of("on", "off") : List.of();
                default -> List.of();
            };
            case "event" -> switch (args.length) {
                case 2 -> List.of("pvp", "truce", "stop");
                case 3 -> second.equals("stop") ? List.of() : List.of("10m", "30m", "1h");
                default -> List.of();
            };
            default -> List.of();
        };
    }
}
