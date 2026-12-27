package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.YamlStore;

public class PvPManager {

    private static final String DATA_FILE = "playerdata.yml";
    private static final long SAVE_DELAY_TICKS = 60L;

    private final PvPTogglePlugin plugin;
    private final Map<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();
    private final Map<UUID, Long> combatTagUntil = new ConcurrentHashMap<>();
    private final Object saveLock = new Object();
    private final AtomicBoolean savePending = new AtomicBoolean(false);

    private LongSupplier clock = System::currentTimeMillis;
    private boolean debugEnabled;
    private long combatTagMillis; // 0 = disabled

    public PvPManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfigValues();
    }

    public void loadConfigValues() {
        this.debugEnabled = plugin.getConfig().getBoolean("debug");
        this.combatTagMillis = Math.max(0, plugin.getConfig().getLong("combat-tag.seconds")) * 1000L;
        // disabling the tag on reload must not leave existing tags blocking /pvp off
        if (combatTagMillis == 0) combatTagUntil.clear();
    }

    void setClock(LongSupplier clock) {
        this.clock = clock;
    }

    /** Tags a player as in combat for the configured duration. */
    public void tagCombat(Player player) {
        if (combatTagMillis > 0) {
            combatTagUntil.put(player.getUniqueId(), clock.getAsLong() + combatTagMillis);
        }
    }

    public boolean isInCombat(Player player) {
        return getCombatRemainingSeconds(player) > 0;
    }

    /** Seconds of combat tag remaining, rounded up; 0 when not in combat. */
    public long getCombatRemainingSeconds(Player player) {
        Long until = combatTagUntil.get(player.getUniqueId());
        if (until == null) return 0;
        long remainingMillis = until - clock.getAsLong();
        return remainingMillis <= 0 ? 0 : (remainingMillis + 999) / 1000;
    }

    /** Tags survive a quit so relogging cannot shake them off; this is what eventually frees them. */
    void removeExpiredCombatTags() {
        long now = clock.getAsLong();
        combatTagUntil.values().removeIf(until -> until <= now);
    }

    public PlayerData getPlayerData(UUID playerUuid) {
        return playerDataMap.computeIfAbsent(playerUuid, id -> newPlayerData());
    }

    public void resetPlayerData(UUID playerUuid) {
        playerDataMap.put(playerUuid, newPlayerData());
        combatTagUntil.remove(playerUuid);
    }

    private PlayerData newPlayerData() {
        PlayerData data = new PlayerData();
        data.setPvpEnabled(plugin.getConfig().getBoolean("default-pvp-state"));
        data.setScoreboardEnabled(plugin.getConfig().getBoolean("scoreboard.default-on"));
        return data;
    }

    int getTrackedPlayerCount() {
        return playerDataMap.size();
    }

    public boolean isEffectivePvPEnabled(Player player) {
        boolean toggle = getPlayerData(player.getUniqueId()).isPvpEnabled();
        boolean inZone = isForcedByZone(player);
        boolean hasDebt = isForcedByDebt(player);
        if (debugEnabled) {
            plugin.getLogger().log(Level.INFO, "[DEBUG] PvP check for {0}: toggle={1}, inZone={2}, hasDebt={3}",
                    new Object[]{player.getName(), toggle, inZone, hasDebt});
        }
        return toggle || inZone || hasDebt;
    }

    public boolean isForcedPvP(Player player) {
        return isForcedByZone(player) || isForcedByDebt(player);
    }

    public boolean isForcedByZone(Player player) {
        return plugin.getZoneManager().isInForcedPvPZone(player.getLocation());
    }

    public boolean isForcedByDebt(Player player) {
        return getPlayerData(player.getUniqueId()).getPvpDebtSeconds() > 0
                && plugin.getPlaytimeManager().appliesTo(player);
    }

    public void loadData() {
        YamlConfiguration config = YamlStore.load(dataFile(), plugin.getLogger());
        ConfigurationSection players = config == null ? null : config.getConfigurationSection("players");
        if (players == null) return;

        for (String key : players.getKeys(false)) {
            ConfigurationSection section = players.getConfigurationSection(key);
            if (section == null) continue;
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().log(Level.WARNING, "Skipping invalid UUID in playerdata.yml: {0}", key);
                continue;
            }
            PlayerData data = newPlayerData();
            data.setPvpEnabled(section.getBoolean("pvp-enabled", data.isPvpEnabled()));
            data.setTotalPlaytimeSeconds(section.getLong("total-playtime-seconds"));
            data.setProcessedCycles(section.getInt("processed-cycles"));
            data.setCycleProgressSeconds(section.getLong("cycle-progress-seconds", PlayerData.PROGRESS_UNKNOWN));
            data.setPvpDebtSeconds(section.getLong("pvp-debt-seconds"));
            data.setScoreboardEnabled(section.getBoolean("scoreboard", data.isScoreboardEnabled()));
            playerDataMap.put(uuid, data);
        }
        plugin.getLogger().log(Level.INFO, "Loaded data for {0} player(s).", playerDataMap.size());
    }

    /** Saves soon, off the main thread. Requests made within the delay share one write. */
    public void requestSave() {
        if (savePending.compareAndSet(false, true)) {
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, this::saveData, SAVE_DELAY_TICKS);
        }
    }

    public void saveData() {
        // the snapshot is taken inside the lock: otherwise an async save that started earlier could
        // finish last and overwrite the shutdown save with older data
        synchronized (saveLock) {
            savePending.set(false);
            YamlConfiguration config = new YamlConfiguration();
            for (Map.Entry<UUID, PlayerData> entry : playerDataMap.entrySet()) {
                String path = "players." + entry.getKey();
                PlayerData data = entry.getValue();
                config.set(path + ".pvp-enabled", data.isPvpEnabled());
                config.set(path + ".total-playtime-seconds", data.getTotalPlaytimeSeconds());
                config.set(path + ".processed-cycles", data.getProcessedCycles());
                if (data.getCycleProgressSeconds() != PlayerData.PROGRESS_UNKNOWN) {
                    config.set(path + ".cycle-progress-seconds", data.getCycleProgressSeconds());
                }
                config.set(path + ".pvp-debt-seconds", data.getPvpDebtSeconds());
                config.set(path + ".scoreboard", data.isScoreboardEnabled());
            }
            YamlStore.save(config, dataFile(), plugin.getLogger());
        }
    }

    private File dataFile() {
        return new File(plugin.getDataFolder(), DATA_FILE);
    }
}
