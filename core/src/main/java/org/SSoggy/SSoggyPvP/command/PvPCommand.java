package org.SSoggy.SSoggyPvP.command;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** {@code /pvp} */
public final class PvPCommand {

    private static final int TOP_COUNT = 10;
    private static final List<String> SUBCOMMANDS =
            List.of("on", "off", "toggle", "status", "menu", "board", "stats", "top", "list");

    private final PvPCore core;

    public PvPCommand(PvPCore core) {
        this.core = core;
    }

    public void run(CommandSource source, String[] args) {
        String action = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        // these also make sense in the console
        switch (action) {
            case "top" -> {
                showTop(source);
                return;
            }
            case "list" -> {
                showList(source);
                return;
            }
            case "stats" -> {
                if (args.length > 1 || source instanceof PvPPlayer) {
                    showStats(source, args.length > 1 ? args[1] : null);
                } else {
                    source.send("§cUsage: /pvp stats <player>");
                }
                return;
            }
            default -> { }
        }
        if (!(source instanceof PvPPlayer player)) {
            core.message(source, "players-only");
            return;
        }
        switch (action) {
            case "on" -> core.rules().setToggle(player, true);
            case "off" -> core.rules().setToggle(player, false);
            case "toggle" -> core.rules().setToggle(player, !core.players().get(player).isPvpEnabled());
            case "status" -> {
                String header = core.config().text("status.header");
                if (!header.isEmpty()) player.send(header);
                core.status().lines(player).forEach(player::send);
            }
            case "menu", "gui" -> openMenu(player);
            case "board" -> core.status().toggleSidebar(player);
            default -> player.send("§cUsage: /pvp <" + String.join("|", SUBCOMMANDS) + ">");
        }
    }

    private void openMenu(PvPPlayer player) {
        if (!core.config().getBoolean("gui.enabled")) {
            core.message(player, "gui-disabled");
            return;
        }
        core.sound(player, "gui-click");
        player.openMenu(core.status().menu(player));
    }

    private void showStats(CommandSource source, String name) {
        UUID id = name == null ? ((PvPPlayer) source).id() : Players.find(core, name);
        if (id == null) {
            core.message(source, "unknown-player", "%player%", name);
            return;
        }
        PlayerData existing = core.players().peek(id);
        PlayerData data = existing != null ? existing : core.players().defaults();
        String header = core.config().text("stats.header", "%player%", Players.name(core, id, name));
        if (!header.isEmpty()) source.send(header);
        core.status().stats(data).stream().filter(line -> !line.isEmpty()).forEach(source::send);
    }

    private void showTop(CommandSource source) {
        List<PlayerData> top = core.stats().top(TOP_COUNT);
        if (top.isEmpty()) {
            core.message(source, "top-empty");
            return;
        }
        String header = core.config().text("stats.top-header");
        if (!header.isEmpty()) source.send(header);
        int place = 1;
        for (PlayerData data : top) {
            String line = core.config().text("stats.top-line", "%place%", String.valueOf(place++), "%player%", data.getName(),
                    "%kills%", String.valueOf(data.getKills()), "%deaths%", String.valueOf(data.getDeaths()));
            if (!line.isEmpty()) source.send(line);
        }
    }

    private void showList(CommandSource source) {
        List<String> names = core.platform().onlinePlayers().stream()
                .filter(player -> !(source instanceof PvPPlayer viewer) || viewer.canSee(player))
                .filter(player -> core.rules().stateOf(player).on())
                .map(PvPPlayer::name).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        core.message(source, names.isEmpty() ? "list-empty" : "list",
                "%count%", String.valueOf(names.size()), "%players%", String.join(", ", names));
    }

    public List<String> complete(CommandSource source, String[] args) {
        if (args.length == 0 || !source.hasPermission(PvPCore.USE_PERMISSION)) return List.of();
        if (args.length == 1) return Text.complete(args[0], SUBCOMMANDS);
        if (args.length == 2 && args[0].equalsIgnoreCase("stats")) {
            return Text.complete(args[1], Players.visibleNames(core, source));
        }
        return List.of();
    }
}
