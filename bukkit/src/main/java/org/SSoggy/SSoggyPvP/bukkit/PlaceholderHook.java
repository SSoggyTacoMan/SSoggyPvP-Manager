package org.SSoggy.SSoggyPvP.bukkit;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

import org.SSoggy.SSoggyPvP.PvPCore;

/** Placeholders such as {@code %ssoggypvp_kills%} for PlaceholderAPI. */
final class PlaceholderHook extends PlaceholderExpansion {

    private final BukkitPlatform platform;
    private final PvPCore core;

    PlaceholderHook(BukkitPlatform platform, PvPCore core) {
        this.platform = platform;
        this.core = core;
    }

    @Override
    public String getIdentifier() {
        return "ssoggypvp";
    }

    @Override
    public String getAuthor() {
        return "SSoggyTacoMan";
    }

    @Override
    public String getVersion() {
        return platform.version();
    }

    /** Keeps the placeholders when PlaceholderAPI is reloaded. */
    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, String key) {
        return player == null || !platform.isRealPlayer(player) ? "" : core.placeholder(platform.player(player), key);
    }
}
