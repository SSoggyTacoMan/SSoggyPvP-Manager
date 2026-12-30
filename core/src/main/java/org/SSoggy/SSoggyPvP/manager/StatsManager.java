package org.SSoggy.SSoggyPvP.manager;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

/** Counts kills, deaths and streaks. */
public final class StatsManager {

    private record Pair(UUID killer, UUID victim) {}

    private final PvPCore core;
    private final Map<Pair, Long> recentKills = new HashMap<>();
    private LongSupplier clock = System::currentTimeMillis;
    private long repeatMillis;
    private long streakEvery;

    public StatsManager(PvPCore core) {
        this.core = core;
        loadConfig();
    }

    public void loadConfig() {
        repeatMillis = core.config().getBetween("stats.same-victim-minutes", 0, 5_256_000L, 0) * 60_000;
        streakEvery = core.config().getAtLeast("kill-feed.streak-every", 0, 0);
    }

    public void setClock(LongSupplier clock) {
        this.clock = clock;
    }

    private static int satInc(int value) {
        return value == Integer.MAX_VALUE ? value : value + 1;
    }

    private void count(UUID killerId, String killerName, PvPPlayer victim) {
        PlayerData winner = core.players().get(killerId);
        PlayerData loser = core.players().get(victim);
        winner.setKills(satInc(winner.getKills()));
        winner.setStreak(satInc(winner.getStreak()));
        loser.setDeaths(satInc(loser.getDeaths()));
        loser.setStreak(0);
        if (streakEvery > 0 && winner.getStreak() % streakEvery == 0) {
            core.broadcast("streak", "%player%", killerName, "%streak%", String.valueOf(winner.getStreak()));
        }
        core.playtime().onKill(core.onlineById().get(killerId), victim);
    }

    /** Ignores killing the same player again too soon, so two friends cannot farm kills or lose debt. */
    public void onKill(UUID killerId, String killerName, PvPPlayer victim) {
        long now = clock.getAsLong();
        Long last = recentKills.put(new Pair(killerId, victim.id()), now);
        if (last == null || now - last >= repeatMillis) count(killerId, killerName, victim);
        core.requestSave();
    }

    public void onKill(PvPPlayer killer, PvPPlayer victim) {
        onKill(killer.id(), killer.name(), victim);
    }

    public void tick() {
        long now = clock.getAsLong();
        recentKills.values().removeIf(last -> now - last >= repeatMillis);
    }

    /** The players with the most kills. */
    public List<PlayerData> top(int count) {
        return core.players().all().values().stream()
                .filter(data -> data.getKills() > 0 && data.getName() != null)
                .sorted(Comparator.comparingInt(PlayerData::getKills).reversed()
                        .thenComparingInt(PlayerData::getDeaths).thenComparing(PlayerData::getName))
                .limit(count).toList();
    }
}
