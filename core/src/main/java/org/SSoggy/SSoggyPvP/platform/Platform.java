package org.SSoggy.SSoggyPvP.platform;

import java.io.File;
import java.util.Collection;
import java.util.UUID;
import java.util.logging.Logger;

/** What the shared code needs from the server it runs on. */
public interface Platform {

    String version();

    /** Where config.yml is. */
    File configFolder();

    /** Where player data, zones and the admin log are. */
    File dataFolder();

    Logger logger();

    Collection<? extends PvPPlayer> onlinePlayers();

    /**
     * Finds a player who joined before this plugin was installed by name, ignoring case, or returns null.
     * Must not ask the internet.
     */
    UUID findOfflinePlayer(String name);

    void broadcast(String text);

    void runAsync(Runnable task);

    /** Reports configured sound, particle and item names this server does not know. */
    void configChanged();
}
