package org.SSoggy.SSoggyPvP.util;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

/** One boss bar per player. Main thread only. */
public final class PlayerBossBars {

    private final Map<UUID, BossBar> bars = new HashMap<>();

    /** Creates the player's bar or updates the existing one. {@code title} must already be colorized. */
    public void show(Player player, String title, BarColor color, BarStyle style, double progress) {
        BossBar bar = bars.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = Bukkit.createBossBar(title, color, style);
            created.addPlayer(player);
            return created;
        });
        bar.setTitle(title);
        bar.setColor(color);
        bar.setStyle(style);
        bar.setProgress(Math.max(0, Math.min(1, progress)));
    }

    public void hide(UUID playerId) {
        BossBar bar = bars.remove(playerId);
        if (bar != null) bar.removeAll();
    }

    public void clear() {
        bars.values().forEach(BossBar::removeAll);
        bars.clear();
    }
}
