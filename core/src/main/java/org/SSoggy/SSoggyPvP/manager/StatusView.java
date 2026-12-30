package org.SSoggy.SSoggyPvP.manager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.model.PvPState.Reason;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** Builds what players see about themselves: the status lines, their stats and the menu. */
public final class StatusView {

    public static final int SLOT_TOGGLE = 10;
    public static final int SLOT_STATUS = 12;
    public static final int SLOT_ZONE = 14;
    public static final int SLOT_STATS = 16;
    public static final int SLOT_SIDEBAR = 21;
    public static final int SLOT_CLOSE = 23;

    private final PvPCore core;

    public StatusView(PvPCore core) {
        this.core = core;
    }

    /** The lines of {@code /pvp status} and the sidebar. Lines that are empty in the config are left out. */
    public List<String> lines(PvPPlayer player) {
        PlayerData data = core.players().get(player);
        PvPState state = core.rules().stateOf(player);
        List<String> lines = new ArrayList<>();

        add(lines, "pvp", "%state%", onOff(state.on()));
        if (state.isForced()) {
            add(lines, "forced", "%reason%", reason(state));
            add(lines, "toggle", "%state%", onOff(data.isPvpEnabled()));
        }
        if (data.getPvpDebtSeconds() > 0 && core.playtime().appliesTo(player)) {
            add(lines, "debt", "%time%", Text.time(data.getPvpDebtSeconds()));
        } else {
            long next = core.playtime().secondsUntilForcedPvP(player);
            if (next >= 0) add(lines, "next-forced", "%time%", Text.time(next));
        }
        long combat = core.combat().secondsLeft(player);
        if (combat > 0) add(lines, "combat", "%time%", Text.time(combat));
        add(lines, "kills", "%kills%", String.valueOf(data.getKills()), "%streak%", String.valueOf(data.getStreak()));
        add(lines, "playtime", "%time%", Text.time(data.getTotalPlaytimeSeconds()));
        return lines;
    }

    private void add(List<String> lines, String key, String... placeholders) {
        String line = core.config().text("status." + key, placeholders);
        if (!line.isEmpty()) lines.add(line);
    }

    public List<String> stats(PlayerData data) {
        double ratio = (double) data.getKills() / Math.max(1, data.getDeaths());
        return List.of(
                core.config().text("stats.kills", "%kills%", String.valueOf(data.getKills())),
                core.config().text("stats.deaths", "%deaths%", String.valueOf(data.getDeaths())),
                core.config().text("stats.ratio", "%ratio%", String.format(Locale.ROOT, "%.2f", ratio)),
                core.config().text("stats.streak", "%streak%", String.valueOf(data.getStreak()),
                        "%best%", String.valueOf(data.getBestStreak())));
    }

    /** What decides the player's PvP, in words. Empty when it is their own toggle. */
    public String reason(PvPState state) {
        return state.isForced() ? core.config().text(state.reason().messageKey) : "";
    }

    public String onOff(boolean on) {
        return core.config().text(on ? "status.on" : "status.off");
    }

    public Menu menu(PvPPlayer player) {
        Config config = core.config();
        PlayerData data = core.players().get(player);
        PvPState state = core.rules().stateOf(player);
        PvPZone zone = core.zones().at(player);
        boolean blocked = state.isForced()
                && state.reason() != Reason.PROTECTED
                && !((state.reason() == Reason.COMBAT || state.reason() == Reason.DEBT) && !data.isPvpEnabled());
        String hint = blocked
                ? config.text(state.on() ? "gui.forced-on" : "gui.forced-off", "%reason%", reason(state))
                : config.text("gui.click-to-toggle");
        String zoneName = zone == null ? "gui.no-zone-name"
                : zone.type() == PvPZone.Type.PVP ? "gui.pvp-zone-name" : "gui.safe-zone-name";

        Map<Integer, Menu.Item> items = new LinkedHashMap<>();
        items.put(SLOT_TOGGLE, new Menu.Item(data.isPvpEnabled() ? Menu.Icon.ON : Menu.Icon.OFF,
                config.text(data.isPvpEnabled() ? "gui.toggle-on" : "gui.toggle-off"), List.of(hint)));
        items.put(SLOT_STATUS, new Menu.Item(Menu.Icon.STATUS, config.text("gui.info-name"), lines(player)));
        items.put(SLOT_ZONE, new Menu.Item(Menu.Icon.ZONE, config.text(zoneName),
                zone == null ? List.of() : List.of(config.text("gui.in-zone-lore", "%zone%", zone.name()))));
        List<String> statsLines = stats(data).stream().filter(line -> !line.isEmpty()).toList();
        items.put(SLOT_STATS, new Menu.Item(Menu.Icon.STATS, config.text("gui.stats-name"), statsLines));
        if (config.getBoolean("scoreboard.enabled")) {
            items.put(SLOT_SIDEBAR, new Menu.Item(Menu.Icon.SIDEBAR,
                    config.text("gui.sidebar-name", "%state%", onOff(data.isScoreboardEnabled())),
                    List.of(config.text("gui.click-to-toggle"))));
        }
        items.put(SLOT_CLOSE, new Menu.Item(Menu.Icon.CLOSE, config.text("gui.close-name"), List.of()));
        return new Menu(config.text("gui.title"), items);
    }

    /** Call when the player clicked a slot of the menu. */
    public void click(PvPPlayer player, int slot) {
        if (!core.config().getBoolean("gui.enabled")) {
            core.later(1, () -> {
                if (player.hasMenuOpen()) player.closeMenu();
            });
            core.message(player, "gui-disabled");
            return;
        }
        switch (slot) {
            case SLOT_TOGGLE -> {
                core.sound(player, "gui-click");
                core.rules().setToggle(player, !core.players().get(player).isPvpEnabled());
            }
            case SLOT_SIDEBAR -> {
                if (!core.config().getBoolean("scoreboard.enabled")) return;
                toggleSidebar(player);
            }
            case SLOT_CLOSE -> {
                core.sound(player, "gui-click");
                // an inventory must not be closed from inside its own click event
                core.later(1, () -> {
                    if (player.hasMenuOpen()) player.closeMenu();
                });
                return;
            }
            default -> {
                return;
            }
        }
        player.openMenu(menu(player));
    }

    public void toggleSidebar(PvPPlayer player) {
        if (!core.config().getBoolean("scoreboard.enabled")) {
            core.message(player, "board-unavailable");
            return;
        }
        PlayerData data = core.players().get(player);
        data.setScoreboardEnabled(!data.isScoreboardEnabled());
        core.requestSave();
        core.updateSidebar(player);
        core.message(player, data.isScoreboardEnabled() ? "board-on" : "board-off");
        core.sound(player, "gui-click");
    }
}
