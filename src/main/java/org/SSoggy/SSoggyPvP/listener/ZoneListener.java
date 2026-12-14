package org.SSoggy.SSoggyPvP.listener;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.SoundUtil;

public class ZoneListener implements Listener {

    private final PvPTogglePlugin plugin;
    private final Map<UUID, Long> chatExitCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> actionbarExitCooldowns = new ConcurrentHashMap<>();
    private Material wandMaterial; // cached wand material
    private String wandDisplayName; // cached wand display name (color-translated)
    private long chatCooldownMillis;
    private long actionbarCooldownMillis;
    private boolean zoneBossbarEnabled;
    private org.bukkit.boss.BarColor zoneBossbarColor;
    private org.bukkit.boss.BarStyle zoneBossbarStyle;
    private String zoneBossbarTitle;
    // active zone boss bars, one per player inside a zone
    private final Map<UUID, org.bukkit.boss.BossBar> zoneBars = new ConcurrentHashMap<>();
    // wand selection preview particles
    private org.bukkit.scheduler.BukkitTask previewTask;
    private boolean previewEnabled;
    private org.bukkit.Particle previewParticle;
    private int previewMaxPointsPerEdge;

    public ZoneListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        this.wandMaterial = ConfigUtil.getWandMaterial(plugin.getConfig());
        this.wandDisplayName = ChatColor.translateAlternateColorCodes('&',
                ConfigUtil.getMessage(plugin.getConfig(), "zone-wand-name", "&ePvP Zone Selector"));
        int chatCooldownSeconds = plugin.getConfig().getInt("zone-exit-cooldowns.chat", 3);
        int actionbarCooldownSeconds = plugin.getConfig().getInt("zone-exit-cooldowns.actionbar", 0);

        if (chatCooldownSeconds < 0) {
            plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid negative value for ''zone-exit-cooldowns.chat'' ({0}); using 0 instead.", chatCooldownSeconds);
            chatCooldownSeconds = 0;
        }

        if (actionbarCooldownSeconds < 0) {
            plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid negative value for ''zone-exit-cooldowns.actionbar'' ({0}); using 0 instead.", actionbarCooldownSeconds);
            actionbarCooldownSeconds = 0;
        }

        this.chatCooldownMillis = chatCooldownSeconds * 1000L;
        this.actionbarCooldownMillis = actionbarCooldownSeconds * 1000L;

        this.zoneBossbarEnabled = plugin.getConfig().getBoolean("zone-bossbar.enabled", true);
        this.zoneBossbarColor = parseEnum(org.bukkit.boss.BarColor.class,
                plugin.getConfig().getString("zone-bossbar.color"), org.bukkit.boss.BarColor.RED);
        this.zoneBossbarStyle = parseEnum(org.bukkit.boss.BarStyle.class,
                plugin.getConfig().getString("zone-bossbar.style"), org.bukkit.boss.BarStyle.SOLID);
        this.zoneBossbarTitle = ConfigUtil.getMessage(plugin.getConfig(), "zone-bossbar.title",
                "&c&l⚔ FORCED PvP ZONE");

        this.previewEnabled = plugin.getConfig().getBoolean("zone-preview.enabled", true);
        this.previewParticle = parseEnum(org.bukkit.Particle.class,
                plugin.getConfig().getString("zone-preview.particle"), org.bukkit.Particle.FLAME);
        this.previewMaxPointsPerEdge = Math.max(1, Math.min(50,
                plugin.getConfig().getInt("zone-preview.max-points-per-edge", 20)));
    }

    /** Starts the repeating task that renders wand selection previews for admins. */
    public void startPreviewTask() {
        previewTask = new org.bukkit.scheduler.BukkitRunnable() {
            @Override
            public void run() {
                renderPreviews();
            }
        }.runTaskTimer(plugin, 10L, 10L);
    }

    public void stopPreviewTask() {
        if (previewTask != null) previewTask.cancel();
        previewTask = null;
    }

    void renderPreviews() {
        if (!previewEnabled) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.hasPermission("pvptoggle.admin")) continue;
            if (!isZoneWand(player.getInventory().getItemInMainHand())) continue;
            Location[] sel = plugin.getZoneManager().getSelection(player.getUniqueId());
            if (sel == null || sel[0] == null || sel[1] == null) continue;
            if (sel[0].getWorld() == null || !sel[0].getWorld().equals(sel[1].getWorld())) continue;
            drawCuboidEdges(player, sel[0], sel[1]);
        }
    }

    private void drawCuboidEdges(Player player, Location a, Location b) {
        int x1 = Math.min(a.getBlockX(), b.getBlockX());
        int y1 = Math.min(a.getBlockY(), b.getBlockY());
        int z1 = Math.min(a.getBlockZ(), b.getBlockZ());
        int x2 = Math.max(a.getBlockX(), b.getBlockX()) + 1;
        int y2 = Math.max(a.getBlockY(), b.getBlockY()) + 1;
        int z2 = Math.max(a.getBlockZ(), b.getBlockZ()) + 1;

        // 12 cuboid edges, each sampled with at most previewMaxPointsPerEdge points
        drawEdge(player, x1, y1, z1, x2, y1, z1);
        drawEdge(player, x1, y2, z1, x2, y2, z1);
        drawEdge(player, x1, y1, z2, x2, y1, z2);
        drawEdge(player, x1, y2, z2, x2, y2, z2);
        drawEdge(player, x1, y1, z1, x1, y2, z1);
        drawEdge(player, x2, y1, z1, x2, y2, z1);
        drawEdge(player, x1, y1, z2, x1, y2, z2);
        drawEdge(player, x2, y1, z2, x2, y2, z2);
        drawEdge(player, x1, y1, z1, x1, y1, z2);
        drawEdge(player, x2, y1, z1, x2, y1, z2);
        drawEdge(player, x1, y2, z1, x1, y2, z2);
        drawEdge(player, x2, y2, z1, x2, y2, z2);
    }

    private void drawEdge(Player player, double x1, double y1, double z1,
                          double x2, double y2, double z2) {
        double length = Math.max(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)), Math.abs(z2 - z1));
        int points = (int) Math.min(previewMaxPointsPerEdge, Math.max(1, Math.ceil(length)));
        for (int i = 0; i <= points; i++) {
            double t = (double) i / points;
            player.spawnParticle(previewParticle,
                    x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t,
                    1, 0, 0, 0, 0);
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("pvptoggle.admin")) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        if (!isZoneWand(item)) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        Action action = event.getAction();

        if (action == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            plugin.getZoneManager().setPosition(player.getUniqueId(), 0, block.getLocation());
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.wand-pos1",
                    "&ePosition 1 &7set to &f(%x%, %y%, %z%)")
                    .replace("%x%", String.valueOf(block.getX()))
                    .replace("%y%", String.valueOf(block.getY()))
                    .replace("%z%", String.valueOf(block.getZ())));
        } else if (action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            plugin.getZoneManager().setPosition(player.getUniqueId(), 1, block.getLocation());
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.wand-pos2",
                    "&ePosition 2 &7set to &f(%x%, %y%, %z%)")
                    .replace("%x%", String.valueOf(block.getX()))
                    .replace("%y%", String.valueOf(block.getY()))
                    .replace("%z%", String.valueOf(block.getZ())));
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null) return;

        Location from = event.getFrom();

        // only check when the player crosses a block boundary or changes world
        // (a teleport can keep identical block coords in another world)
        boolean changedWorld = from.getWorld() != to.getWorld();
        if (!changedWorld
                && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        boolean wasInZone = plugin.getZoneManager().isInForcedPvPZone(from);
        boolean isInZone  = plugin.getZoneManager().isInForcedPvPZone(to);

        if (!wasInZone && isInZone) {
            Player player = event.getPlayer();
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.zone-enter",
                    "&c&l⚔ You entered a forced PvP zone!"));
            MessageUtil.sendActionBar(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.zone-enter-actionbar",
                    "&c&l⚔ FORCED PVP ZONE ⚔"));
            SoundUtil.playConfigured(player, plugin.getConfig(), "zone-enter");
            org.SSoggy.SSoggyPvP.util.TitleUtil.send(player, plugin.getConfig(), "zone-enter",
                    "&c&l⚔ FORCED PvP ZONE", "&7You can't disable PvP here");
            showZoneBar(player);
        } else if (wasInZone && !isInZone) {
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();
            long currentTime = System.currentTimeMillis();

            if (isCooldownReady(chatExitCooldowns, playerId, chatCooldownMillis, currentTime)) {
                MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.zone-exit",
                        "&a&l✓ You left the forced PvP zone."));
            }

            if (isCooldownReady(actionbarExitCooldowns, playerId, actionbarCooldownMillis, currentTime)) {
                MessageUtil.sendActionBar(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.zone-exit-actionbar",
                        "&a&l✓ You left the forced PvP zone."));
            }

            SoundUtil.playConfigured(player, plugin.getConfig(), "zone-exit");
            hideZoneBar(playerId);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // clean up per-player state when they leave to prevent memory leaks
        UUID playerId = event.getPlayer().getUniqueId();
        chatExitCooldowns.remove(playerId);
        actionbarExitCooldowns.remove(playerId);
        hideZoneBar(playerId);
        plugin.getZoneManager().clearSelection(playerId);
    }

    private void showZoneBar(Player player) {
        if (!zoneBossbarEnabled) return;
        org.bukkit.boss.BossBar bar = zoneBars.computeIfAbsent(player.getUniqueId(), k -> {
            org.bukkit.boss.BossBar created = org.bukkit.Bukkit.createBossBar("", zoneBossbarColor, zoneBossbarStyle);
            created.addPlayer(player);
            return created;
        });
        bar.setTitle(ChatColor.translateAlternateColorCodes('&', zoneBossbarTitle));
        bar.setProgress(1.0);
    }

    private void hideZoneBar(UUID playerId) {
        org.bukkit.boss.BossBar bar = zoneBars.remove(playerId);
        if (bar != null) bar.removeAll();
    }

    private boolean isCooldownReady(Map<UUID, Long> cooldownMap, UUID playerId, long cooldownMillis, long currentTime) {
        // early return when cooldown is disabled to avoid unnecessary map operations
        if (cooldownMillis == 0) {
            return true;
        }

        // use AtomicBoolean to capture whether cooldown was ready inside the lambda
        // this avoids false positives when lastTime equals currentTime from a previous call
        final AtomicBoolean wasReady = new AtomicBoolean(false);
        cooldownMap.compute(playerId, (id, lastTime) -> {
            if (lastTime == null || (currentTime - lastTime) >= cooldownMillis) {
                wasReady.set(true);
                return currentTime; // cooldown ready - update timestamp
            }
            return lastTime; // cooldown not ready - keep old timestamp
        });

        return wasReady.get();
    }

    private boolean isZoneWand(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        if (item.getType() != wandMaterial) return false;
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        return meta.getDisplayName().equals(wandDisplayName);
    }
}
