package org.SSoggy.SSoggyPvP.manager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

/** Tells players when they enter or leave a zone, and draws the outline of a wand selection. */
public final class ZoneTracker {

    private static final double PREVIEW_DISTANCE = 96;

    private final PvPCore core;
    private final Map<UUID, PvPZone> current = new HashMap<>();
    private final Map<UUID, Long> lastExitChat = new HashMap<>();
    private final Map<UUID, Long> lastExitActionbar = new HashMap<>();
    private long chatCooldownMillis;
    private long actionbarCooldownMillis;
    private boolean bossbarEnabled;
    private BarColor bossbarColor;
    private BarColor safeBossbarColor;
    private BarStyle bossbarStyle;
    private boolean previewEnabled;
    private int previewPointsPerEdge;

    public ZoneTracker(PvPCore core) {
        this.core = core;
        loadConfig();
    }

    public void loadConfig() {
        Config config = core.config();
        chatCooldownMillis = config.getBetween("zone-exit-cooldowns.chat", 0, 86_400L * 365, 0) * 1000;
        actionbarCooldownMillis = config.getBetween("zone-exit-cooldowns.actionbar", 0, 86_400L * 365, 0) * 1000;
        bossbarEnabled = config.getBoolean("zone-bossbar.enabled");
        bossbarColor = config.getEnum("zone-bossbar.color", BarColor.class, BarColor.RED);
        safeBossbarColor = config.getEnum("zone-bossbar.safe-color", BarColor.class, BarColor.GREEN);
        bossbarStyle = config.getEnum("zone-bossbar.style", BarStyle.class, BarStyle.SOLID);
        previewEnabled = config.getBoolean("zone-preview.enabled");
        previewPointsPerEdge = (int) Math.max(1, Math.min(50, config.getLong("zone-preview.max-points-per-edge")));
    }

    /**
     * Checks where everyone is. Movement events would miss teleports, respawns, logins, vehicles, and
     * zones that are created, deleted or reloaded around a player who stands still.
     */
    public void tick() {
        core.platform().onlinePlayers().forEach(this::update);
    }

    public void drawSelections() {
        if (previewEnabled) core.platform().onlinePlayers().forEach(this::drawSelection);
    }

    private void update(PvPPlayer player) {
        PvPZone zone = core.zones().at(player);
        PvPZone previous = zone == null ? current.remove(player.id()) : current.put(player.id(), zone);
        PvPZone.Type type = zone == null ? null : zone.type();
        PvPZone.Type previousType = previous == null ? null : previous.type();
        if (type != previousType) {
            if (type == null) announceExit(player, previousType);
            else announceEnter(player, type);
        }
        if (zone != null && bossbarEnabled) {
            boolean safe = type == PvPZone.Type.SAFE;
            player.showBar(PvPPlayer.Bar.ZONE,
                    core.config().text(safe ? "zone-bossbar.safe-title" : "zone-bossbar.title", "%zone%", zone.name()),
                    safe ? safeBossbarColor : bossbarColor, bossbarStyle, 1);
        } else {
            player.hideBar(PvPPlayer.Bar.ZONE);
        }
    }

    public void forget(UUID playerId) {
        current.remove(playerId);
        lastExitChat.remove(playerId);
        lastExitActionbar.remove(playerId);
    }

    private void announceEnter(PvPPlayer player, PvPZone.Type type) {
        String key = type == PvPZone.Type.SAFE ? "safe-zone-enter" : "zone-enter";
        core.message(player, key);
        core.actionBar(player, key + "-actionbar");
        core.sound(player, key);
        core.title(player, key);
    }

    private void announceExit(PvPPlayer player, PvPZone.Type type) {
        String key = type == PvPZone.Type.SAFE ? "safe-zone-exit" : "zone-exit";
        if (cooldownPassed(lastExitChat, player, chatCooldownMillis)) core.message(player, key);
        if (cooldownPassed(lastExitActionbar, player, actionbarCooldownMillis)) core.actionBar(player, key + "-actionbar");
        core.sound(player, key);
    }

    private static boolean cooldownPassed(Map<UUID, Long> lastSent, PvPPlayer player, long cooldownMillis) {
        long now = System.currentTimeMillis();
        Long last = lastSent.get(player.id());
        if (last != null && now - last < cooldownMillis) return false;
        lastSent.put(player.id(), now);
        return true;
    }

    /** Handles a click on a block with the wand. Returns true when the click should do nothing else. */
    public boolean onWandClick(PvPPlayer player, boolean leftClick, int x, int y, int z) {
        if (!player.holdsWand() || !player.hasPermission(PvPCore.ADMIN_PERMISSION)) return false;
        core.zones().select(player.id(), leftClick ? 0 : 1, player.world(), x, y, z);
        core.message(player, leftClick ? "wand-pos1" : "wand-pos2",
                "%x%", String.valueOf(x), "%y%", String.valueOf(y), "%z%", String.valueOf(z));
        return true;
    }

    private void drawSelection(PvPPlayer player) {
        ZoneManager.Selection selection = core.zones().selection(player.id());
        if (selection == null || !selection.isComplete() || !selection.world().equals(player.world())
                || !player.holdsWand() || !player.hasPermission(PvPCore.ADMIN_PERMISSION)) {
            return;
        }
        double[] min = new double[3];
        double[] max = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            min[axis] = Math.min(selection.corner(0)[axis], selection.corner(1)[axis]);
            max[axis] = Math.max(selection.corner(0)[axis], selection.corner(1)[axis]) + 1;
        }
        // each axis has four parallel edges, one per combination of the two other axes' sides
        for (int axis = 0; axis < 3; axis++) {
            int second = (axis + 1) % 3;
            int third = (axis + 2) % 3;
            for (int side = 0; side < 4; side++) {
                double[] point = new double[3];
                point[second] = (side & 1) == 0 ? min[second] : max[second];
                point[third] = (side & 2) == 0 ? min[third] : max[third];
                double length = max[axis] - min[axis];
                int steps = (int) Math.min(previewPointsPerEdge, length);
                for (int step = 0; step <= steps; step++) {
                    point[axis] = min[axis] + length * step / steps;
                    if (isNear(player, point)) player.particle(point[0], point[1], point[2]);
                }
            }
        }
    }

    private static boolean isNear(PvPPlayer player, double[] point) {
        double dx = point[0] - player.x();
        double dy = point[1] - player.y();
        double dz = point[2] - player.z();
        return dx * dx + dy * dy + dz * dz < PREVIEW_DISTANCE * PREVIEW_DISTANCE;
    }
}
