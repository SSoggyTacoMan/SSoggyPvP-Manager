package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public final class YamlUtil {

    private static final Logger LOGGER = Logger.getLogger(YamlUtil.class.getName());

    private YamlUtil() {}

    private static File getSafeFile(File dataFolder, String filename) {
        if (dataFolder == null || filename == null) return null;
        try {
            File file = new File(dataFolder, filename).getCanonicalFile();
            File folder = dataFolder.getCanonicalFile();
            if (file.toPath().startsWith(folder.toPath())) {
                return file;
            }
        } catch (IOException e) {
            return null;
        }
        return null;
    }

    /**
     * Loads a YAML config file safely, returning null (and logging a warning) when missing,
     * unreadable or corrupt. Has no Bukkit server calls, so it can run off the main thread.
     */
    public static YamlConfiguration loadConfig(File dataFolder, String filename, Logger logger) {
        Logger effectiveLogger = logger != null ? logger : LOGGER;
        File file = getSafeFile(dataFolder, filename);
        if (file == null) {
            effectiveLogger.log(Level.WARNING, "Blocked potential path traversal attempt: {0}", filename);
            return null;
        }
        if (!file.exists()) return null;
        return loadYaml(file, filename, effectiveLogger);
    }

    public static ConfigurationSection loadSection(File dataFolder, String filename, String sectionKey) {
        return loadSection(dataFolder, filename, sectionKey, LOGGER);
    }

    public static ConfigurationSection loadSection(File dataFolder, String filename, String sectionKey,
                                                   Logger logger) {
        Logger effectiveLogger = logger != null ? logger : LOGGER;
        File file = getSafeFile(dataFolder, filename);
        if (file == null) {
            effectiveLogger.log(Level.WARNING, "Blocked potential path traversal attempt: {0}", filename);
            return null;
        }

        if (!file.exists()) {
            // file doesn't exist - expected on first run
            return null;
        }

        YamlConfiguration config = loadYaml(file, filename, effectiveLogger);
        if (config == null) return null; // corrupt/unreadable file is left untouched
        ConfigurationSection section = config.getConfigurationSection(sectionKey);

        if (section == null) {
            // file exists but section is missing - log for debugging
            effectiveLogger.log(
                Level.FINE,
                "Configuration section ''{0}'' not found in {1}",
                new Object[]{sectionKey, filename}
            );
        }

        return section;
    }

    private static YamlConfiguration loadYaml(File file, String filename, Logger logger) {
        YamlConfiguration config = new YamlConfiguration();
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            config.load(reader);
            return config;
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to load {0}: {1}; file left untouched",
                    new Object[]{filename, e.getMessage()});
            return null;
        }
    }

    public static void saveConfig(YamlConfiguration config, File dataFolder, String filename, 
                                   Logger logger, String errorMessage) {
        File file = getSafeFile(dataFolder, filename);
        if (file == null) {
            logger.log(Level.WARNING, "Blocked potential path traversal attempt while saving: {0}", filename);
            return;
        }

        try {
            config.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, errorMessage, e);
        }
    }
}
