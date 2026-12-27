package org.SSoggy.SSoggyPvP.listener;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.PlayerBossBars;
import org.SSoggy.SSoggyPvP.util.SoundUtil;
import org.SSoggy.SSoggyPvP.util.TitleUtil;
import org.SSoggy.SSoggyPvP.util.ZoneWand;

/** Tells players when they enter or leave a forced zone, and handles the selection wand. */
public class ZoneListener implements Listener {

    private final PvPTogglePlugin plugin;
    private final Set<UUID> insideZone = new HashSet<>();
    private final PlayerBossBars zoneBars = new PlayerBossBars();
    private final Map<UUID, Long> lastExitChat = new HashMap<>();
    private final Map<UUID, Long> lastExitActionbar = new HashMap<>();
    private BukkitTask task;

    private long chatCooldownMillis;
    private long actionbarCooldownMillis;
    private boolean bossbarEnabled;
    private BarColor bossbarColor;
    private BarStyle bossbarStyle;
    private String bossbarTitle;
    private boolean previewEnabled;
    private Particle previewParticle;
    private int previewPointsPerEdge;

    public ZoneListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        FileConfiguration config = plugin.getConfig();
        Logger logger = plugin.getLogger();
        chatCooldownMillis = ConfigUtil.getAtLeast(config, "zone-exit-cooldowns.chat", 0, 0, logger) * 1000;
        actionbarCooldownMillis = ConfigUtil.getAtLeast(config, "zone-exit-cooldowns.actionbar", 0, 0, logger) * 1000;

        bossbarEnabled = config.getBoolean("zone-bossbar.enabled");
        bossbarColor = ConfigUtil.getEnum(config, "zone-bossbar.color", BarColor.class, BarColor.RED, logger);
        bossbarStyle = ConfigUtil.getEnum(config, "zone-bossbar.style", BarStyle.class, BarStyle.SOLID, logger);
        bossbarTitle = MessageUtil.colorize(ConfigUtil.getMessage(config, "zone-bossbar.title"));

        previewEnabled = config.getBoolean("zone-preview.enabled");
        previewParticle = ConfigUtil.getEnum(config, "zone-preview.particle", Particle.class, Particle.FLAME, logger);
        if (previewParticle.getDataType() != Void.class) {
            logger.log(Level.WARNING, "Particle {0} needs extra data and cannot be used for ''zone-preview.particle'', using FLAME.",
                    previewParticle);
            previewParticle = Particle.FLAME;
        }
        previewPointsPerEdge = Math.max(1, Math.min(50, config.getInt("zone-preview.max-points-per-edge")));
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 10L, 10L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        zoneBars.clear();
        insideZone.clear();
    }

    /**
     * Movement alone misses teleports, respawns, logins, vehicles, and zones that are created, deleted
     * or reloaded around a player who stands still, so everyone is re-checked twice a second.
     */
    void refresh() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updateZoneState(player, player.getLocation());
            if (previewEnabled) renderPreview(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ())) {
            return;
        }
        updateZoneState(event.getPlayer(), to);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        insideZone.remove(playerId);
        zoneBars.hide(playerId);
        lastExitChat.remove(playerId);
        lastExitActionbar.remove(playerId);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent event) {
        plugin.getZoneManager().clearSelectionsIn(event.getWorld());
    }

    private void updateZoneState(Player player, Location location) {
        UUID playerId = player.getUniqueId();
        boolean inside = plugin.getZoneManager().isInForcedPvPZone(location);
        if (inside && insideZone.add(playerId)) {
            announceEnter(player);
        } else if (!inside && insideZone.remove(playerId)) {
            announceExit(player);
        }
        if (inside && bossbarEnabled) {
            zoneBars.show(player, bossbarTitle, bossbarColor, bossbarStyle, 1.0);
        } else {
            zoneBars.hide(playerId);
        }
    }

    private void announceEnter(Player player) {
        FileConfiguration config = plugin.getConfig();
        MessageUtil.send(player, ConfigUtil.getMessage(config, "messages.zone-enter"));
        MessageUtil.sendActionBar(player, ConfigUtil.getMessage(config, "messages.zone-enter-actionbar"));
        SoundUtil.playConfigured(player, config, "zone-enter");
        TitleUtil.send(player, config, "zone-enter");
    }

    private void announceExit(Player player) {
        FileConfiguration config = plugin.getConfig();
        if (cooldownPassed(lastExitChat, player, chatCooldownMillis)) {
            MessageUtil.send(player, ConfigUtil.getMessage(config, "messages.zone-exit"));
        }
        if (cooldownPassed(lastExitActionbar, player, actionbarCooldownMillis)) {
            MessageUtil.sendActionBar(player, ConfigUtil.getMessage(config, "messages.zone-exit-actionbar"));
        }
        SoundUtil.playConfigured(player, config, "zone-exit");
    }

    private static boolean cooldownPassed(Map<UUID, Long> lastSent, Player player, long cooldownMillis) {
        long now = System.currentTimeMillis();
        Long last = lastSent.get(player.getUniqueId());
        if (last != null && now - last < cooldownMillis) return false;
        lastSent.put(player.getUniqueId(), now);
        return true;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Action action = event.getAction();
        if (block == null || event.getHand() != EquipmentSlot.HAND
                || (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        Player player = event.getPlayer();
        if (!ZoneWand.isWand(plugin, event.getItem()) || !player.hasPermission("pvptoggle.admin")) return;

        event.setCancelled(true);
        boolean first = action == Action.LEFT_CLICK_BLOCK;
        plugin.getZoneManager().setPosition(player.getUniqueId(), first ? 0 : 1, block.getLocation());
        MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(),
                first ? "messages.wand-pos1" : "messages.wand-pos2",
                "%x%", String.valueOf(block.getX()),
                "%y%", String.valueOf(block.getY()),
                "%z%", String.valueOf(block.getZ())));
    }

    /** Outlines the current selection for an admin who is holding the wand. */
    private void renderPreview(Player player) {
        Location[] selection = plugin.getZoneManager().getSelection(player.getUniqueId());
        if (selection == null || selection[0] == null || selection[1] == null) return;
        if (!player.getWorld().equals(selection[0].getWorld())
                || !player.getWorld().equals(selection[1].getWorld())) return;
        if (!player.hasPermission("pvptoggle.admin")
                || !ZoneWand.isWand(plugin, player.getInventory().getItemInMainHand())) return;

        double[] min = new double[3];
        double[] max = new double[3];
        int[] a = {selection[0].getBlockX(), selection[0].getBlockY(), selection[0].getBlockZ()};
        int[] b = {selection[1].getBlockX(), selection[1].getBlockY(), selection[1].getBlockZ()};
        for (int axis = 0; axis < 3; axis++) {
            min[axis] = Math.min(a[axis], b[axis]);
            max[axis] = Math.max(a[axis], b[axis]) + 1;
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
                    player.spawnParticle(previewParticle, point[0], point[1], point[2], 1, 0, 0, 0, 0);
                }
            }
        }
    }
}
