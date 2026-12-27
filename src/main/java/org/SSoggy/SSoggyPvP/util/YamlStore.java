package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** Loads and saves the plugin's data files without ever losing the previous contents. */
public final class YamlStore {

    private YamlStore() {}

    /**
     * Reads a data file. A missing file yields an empty configuration. An unreadable one is copied
     * to {@code <name>.broken-<timestamp>} and yields null, so a later save cannot destroy it.
     */
    public static YamlConfiguration load(File file, Logger logger) {
        YamlConfiguration config = new YamlConfiguration();
        if (!file.exists()) return config;
        try {
            config.load(file);
            return config;
        } catch (IOException | InvalidConfigurationException e) {
            File backup = new File(file.getParentFile(), file.getName() + ".broken-" + System.currentTimeMillis());
            try {
                Files.copy(file.toPath(), backup.toPath());
                logger.log(Level.SEVERE, "Could not read " + file.getName() + ". A copy was kept as " + backup.getName(), e);
            } catch (IOException copyError) {
                e.addSuppressed(copyError);
                logger.log(Level.SEVERE, "Could not read or back up " + file.getName(), e);
            }
            return null;
        }
    }

    /** Writes to a temporary file first, so a crash mid-write leaves the old file intact. */
    public static boolean save(YamlConfiguration config, File file, Logger logger) {
        Path target = file.toPath();
        Path temp = target.resolveSibling(file.getName() + ".tmp");
        try {
            // renaming over a file works even when it cannot be read, and would destroy what is in it
            if (Files.exists(target) && !Files.isReadable(target)) throw new AccessDeniedException(file.getPath());
            config.save(temp.toFile());
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not save " + file.getName(), e);
            return false;
        }
    }
}
