package org.SSoggy.SSoggyPvP.manager;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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

    public PlayerStore(PvPCore core) {
        this.core = core;
    }

    public PlayerData get(PvPPlayer player) {
        return get(player.id());
    }

    public PlayerData get(UUID id) {
        return players.computeIfAbsent(id, key -> newData());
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
        if (root == null) return;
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
        data.setProcessedCycles((int) number(saved, "processed-cycles", 0));
        data.setCycleProgressSeconds(number(saved, "cycle-progress-seconds", PlayerData.PROGRESS_UNKNOWN));
        data.setPvpDebtSeconds(number(saved, "pvp-debt-seconds", 0));
        data.setKills((int) number(saved, "kills", 0));
        data.setDeaths((int) number(saved, "deaths", 0));
        data.setStreak((int) number(saved, "streak", 0));
        data.setBestStreak((int) Math.max(data.getStreak(), number(saved, "best-streak", 0)));
        return data;
    }

    private static long number(Map<String, Object> saved, String key, long fallback) {
        return saved.get(key) instanceof Number number ? number.longValue() : fallback;
    }

    /** May run on any thread. */
    public void save() {
        // the snapshot is taken inside the lock: otherwise an async save that started earlier could
        // finish last and overwrite the shutdown save with older data
        synchronized (saveLock) {
            Map<String, Object> section = new LinkedHashMap<>();
            players.forEach((id, data) -> section.put(id.toString(), write(data)));
            YamlStore.save(Map.of("players", section), core.file(FILE), core.platform().logger());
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
