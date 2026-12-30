package org.SSoggy.SSoggyPvP.bukkit;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.platform.Platform;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

final class BukkitPlatform implements Platform {

    private static final long OFFLINE_CACHE_MILLIS = 60_000L;
    private static final Method GET_OFFLINE_IF_CACHED = findOfflineIfCached();

    private final JavaPlugin plugin;
    private final NamespacedKey wandKey;
    private final Map<UUID, BukkitPlayer> players = new ConcurrentHashMap<>();
    private Map<String, UUID> offlineCache = Map.of();
    private long offlineCacheAt;
    private PvPCore core;
    private Material wandMaterial = Material.BLAZE_ROD;
    private Particle previewParticle = Particle.FLAME;

    BukkitPlatform(JavaPlugin plugin) {
        this.plugin = plugin;
        this.wandKey = new NamespacedKey(plugin, "zone_wand");
    }

    void setCore(PvPCore core) {
        this.core = core;
    }

    BukkitPlayer add(Player player) {
        BukkitPlayer added = new BukkitPlayer(this, player);
        players.put(player.getUniqueId(), added);
        return added;
    }

    void remove(Player player) {
        players.remove(player.getUniqueId());
    }

    /** Also accepts players who already left, such as the shooter of an arrow that is still flying. */
    BukkitPlayer player(Player player) {
        BukkitPlayer known = players.get(player.getUniqueId());
        return known != null ? known : new BukkitPlayer(this, player);
    }

    /** False for the fake players other plugins use as NPCs. */
    boolean isRealPlayer(Player player) {
        return players.containsKey(player.getUniqueId());
    }

    /** True for online real players and real players who previously joined (and later disconnected). */
    boolean isKnownPlayer(Player player) {
        return players.containsKey(player.getUniqueId()) || core.players().peek(player.getUniqueId()) != null;
    }

    @Override
    public String version() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public File configFolder() {
        return plugin.getDataFolder();
    }

    @Override
    public File dataFolder() {
        return plugin.getDataFolder();
    }

    @Override
    public Logger logger() {
        return plugin.getLogger();
    }

    @Override
    public Collection<? extends PvPPlayer> onlinePlayers() {
        return List.copyOf(players.values());
    }

    @Override
    public UUID findOfflinePlayer(String name) {
        if (GET_OFFLINE_IF_CACHED != null) {
            try {
                Object offline = GET_OFFLINE_IF_CACHED.invoke(null, name);
                return offline instanceof OfflinePlayer found ? found.getUniqueId() : null;
            } catch (ReflectiveOperationException ignored) { }
        }
        long now = System.currentTimeMillis();
        if (offlineCacheAt == 0 || now - offlineCacheAt >= OFFLINE_CACHE_MILLIS) {
            Map<String, UUID> rebuilt = new HashMap<>();
            for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
                if (offline.getName() != null) rebuilt.putIfAbsent(offline.getName().toLowerCase(Locale.ROOT), offline.getUniqueId());
            }
            offlineCache = rebuilt;
            offlineCacheAt = now;
        }
        return offlineCache.get(name.toLowerCase(Locale.ROOT));
    }

    private static Method findOfflineIfCached() {
        try {
            return Bukkit.class.getMethod("getOfflinePlayerIfCached", String.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    @Override
    public void broadcast(String text) {
        Bukkit.broadcastMessage(text);
    }

    @Override
    public void runAsync(Runnable task) {
        // the scheduler refuses new tasks while the plugin is being disabled
        if (plugin.isEnabled()) Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        else task.run();
    }

    @Override
    public void configChanged() {
        Config config = core.config();
        String material = config.getString("zone-wand-material");
        Material found = Material.matchMaterial(material.trim());
        boolean usable = found != null && !found.isAir() && found.isItem();
        wandMaterial = usable ? found : Material.BLAZE_ROD;
        if (!usable) {
            logger().log(Level.WARNING, "''{0}'' cannot be used for ''zone-wand-material'', using BLAZE_ROD.", material);
        }
        previewParticle = config.getEnum("zone-preview.particle", Particle.class, Particle.FLAME);
        if (previewParticle.getDataType() != Void.class) {
            logger().log(Level.WARNING, "Particle {0} needs extra data and cannot be used for ''zone-preview.particle'', using FLAME.",
                    previewParticle);
            previewParticle = Particle.FLAME;
        }
        for (String key : config.keys("sounds")) {
            String name = config.getString("sounds." + key);
            if (!key.equals("enabled") && !name.isBlank() && !isSoundKey(name) && parseSound(name) == null) {
                logger().log(Level.WARNING, "Unknown sound ''{0}'' for ''sounds.{1}'' in config.yml, it will be silent.",
                        new Object[]{name, key});
            }
        }
        // the server checks command permissions itself, so it has to be told our message
        for (String name : List.of("pvp", "pvpadmin")) {
            PluginCommand command = plugin.getCommand(name);
            if (command != null) command.setPermissionMessage(config.text("messages.no-permission"));
        }
    }

    static boolean isSoundKey(String name) {
        return name.indexOf('.') >= 0 || name.indexOf(':') >= 0;
    }

    static Sound parseSound(String name) {
        try {
            return Sound.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    Particle previewParticle() {
        return previewParticle;
    }

    /** The wand carries a hidden tag, so renamed or look-alike items never match. */
    ItemStack createWand() {
        ItemStack wand = new ItemStack(wandMaterial);
        ItemMeta meta = wand.getItemMeta();
        meta.setDisplayName(core.config().text("zone-wand-name"));
        meta.setLore(List.of("§7Left click: set position 1", "§7Right click: set position 2"));
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
        wand.setItemMeta(meta);
        return wand;
    }

    boolean isWand(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }
}
