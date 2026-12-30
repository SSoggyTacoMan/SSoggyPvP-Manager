package org.SSoggy.SSoggyPvP.manager;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.YamlStore;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

/** The saved data of every player who ever joined, kept in playerdata.yml. */
public final class PlayerStore {

    private static final String FILE = "playerdata.yml";

    private final PvPCore core;
    private final Map<UUID, PlayerData> players = new ConcurrentHashMap<>();
    private final Object saveLock = new Object();
    private final AtomicLong nextSnapshotSeq = new AtomicLong();
    private long writtenSnapshotSeq;
    private volatile boolean loadFailed;

    public PlayerStore(PvPCore core) {
        this.core = core;
    }

    public PlayerData get(PvPPlayer player) {
        return get(player.id());
    }

    public PlayerData get(UUID id) {
        return players.computeIfAbsent(id, key -> newData());
    }

    /** Returns the player's data without creating a persistent empty record, or null if absent. */
    public PlayerData peek(UUID id) {
        return players.get(id);
    }

    public PlayerData defaults() {
        return newData();
    }

    public Map<UUID, PlayerData> all() {
        return players;
    }

    public void reset(UUID id) {
        PlayerData data = newData();
        data.setName(get(id).getName());
        players.put(id, data);
    }

    private PlayerData newData() {
        PlayerData data = new PlayerData();
        data.setPvpEnabled(core.config().getBoolean("default-pvp-state"));
        data.setScoreboardEnabled(core.config().getBoolean("scoreboard.default-on"));
        return data;
    }

    public void load() {
        Logger logger = core.platform().logger();
        Map<String, Object> root = YamlStore.load(core.file(FILE), logger);
        if (root == null) {
            loadFailed = true;
            logger.severe("Refusing to overwrite playerdata.yml until it is fixed and the server restarts.");
            return;
        }
        loadFailed = false;
        Map<String, Object> section = YamlStore.section(root, "players");
        for (String key : section.keySet()) {
            try {
                players.put(UUID.fromString(key), read(YamlStore.section(section, key)));
            } catch (IllegalArgumentException e) {
                logger.log(Level.WARNING, "Skipping invalid UUID in playerdata.yml: {0}", key);
            }
        }
        logger.log(Level.INFO, "Loaded data for {0} player(s).", String.valueOf(players.size()));
    }

    private PlayerData read(Map<String, Object> saved) {
        PlayerData data = newData();
        if (saved.get("name") instanceof String name) data.setName(name);
        if (saved.get("pvp-enabled") instanceof Boolean on) data.setPvpEnabled(on);
        if (saved.get("scoreboard") instanceof Boolean on) data.setScoreboardEnabled(on);
        data.setTotalPlaytimeSeconds(number(saved, "total-playtime-seconds", 0));
        data.setProcessedCycles(clampedInt(saved, "processed-cycles"));
        long progress = number(saved, "cycle-progress-seconds", PlayerData.PROGRESS_UNKNOWN);
        data.setCycleProgressSeconds(progress == PlayerData.PROGRESS_UNKNOWN ? PlayerData.PROGRESS_UNKNOWN : Math.max(0, progress));
        data.setPvpDebtSeconds(number(saved, "pvp-debt-seconds", 0));
        data.setKills(clampedInt(saved, "kills"));
        data.setDeaths(clampedInt(saved, "deaths"));
        data.setStreak(clampedInt(saved, "streak"));
        data.setBestStreak(Math.max(data.getStreak(), clampedInt(saved, "best-streak")));
        return data;
    }

    private static int clampedInt(Map<String, Object> saved, String key) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, number(saved, key, 0)));
    }

    private static long number(Map<String, Object> saved, String key, long fallback) {
        return saved.get(key) instanceof Number number ? number.longValue() : fallback;
    }

    /** Takes a consistent snapshot on the main thread and writes it asynchronously. */
    public void saveAsync() {
        if (loadFailed) return;
        long seq = nextSnapshotSeq.incrementAndGet();
        Map<String, Object> snapshot = snapshot();
        core.platform().runAsync(() -> writeSnapshot(seq, snapshot));
    }

    /** Saves synchronously on the current thread (used during shutdown). */
    public void save() {
        if (loadFailed) return;
        long seq = nextSnapshotSeq.incrementAndGet();
        writeSnapshot(seq, snapshot());
    }

    private Map<String, Object> snapshot() {
        Map<String, Object> section = new LinkedHashMap<>();
        players.forEach((id, data) -> section.put(id.toString(), write(data)));
        return section;
    }

    private void writeSnapshot(long seq, Map<String, Object> section) {
        synchronized (saveLock) {
            if (loadFailed || seq < writtenSnapshotSeq) return;
            if (YamlStore.save(Map.of("players", section), core.file(FILE), core.platform().logger())) {
                writtenSnapshotSeq = seq;
            }
        }
    }

    private static Map<String, Object> write(PlayerData data) {
        Map<String, Object> saved = new LinkedHashMap<>();
        if (data.getName() != null) saved.put("name", data.getName());
        saved.put("pvp-enabled", data.isPvpEnabled());
        saved.put("total-playtime-seconds", data.getTotalPlaytimeSeconds());
        saved.put("processed-cycles", data.getProcessedCycles());
        if (data.getCycleProgressSeconds() != PlayerData.PROGRESS_UNKNOWN) {
            saved.put("cycle-progress-seconds", data.getCycleProgressSeconds());
        }
        saved.put("pvp-debt-seconds", data.getPvpDebtSeconds());
        saved.put("scoreboard", data.isScoreboardEnabled());
        saved.put("kills", data.getKills());
        saved.put("deaths", data.getDeaths());
        saved.put("streak", data.getStreak());
        saved.put("best-streak", data.getBestStreak());
        return saved;
    }
}
