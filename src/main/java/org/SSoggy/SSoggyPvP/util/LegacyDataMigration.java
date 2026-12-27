package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Up to 2.2.x the plugin was called PolarPvP-Manager and kept its files in a folder of that name. */
public final class LegacyDataMigration {

    public static final String OLD_PLUGIN_NAME = "PolarPvP-Manager";
    private static final List<String> FILES = List.of("config.yml", "playerdata.yml", "zones.yml");

    private LegacyDataMigration() {}

    /**
     * Copies the old files on the first start under the new name. The old folder is left untouched.
     * Returns false when copying failed; nothing is left behind then, so the next start tries again.
     */
    public static boolean run(File dataFolder, Logger logger) {
        File oldFolder = new File(dataFolder.getParentFile(), OLD_PLUGIN_NAME);
        if (!oldFolder.isDirectory() || FILES.stream().anyMatch(name -> new File(dataFolder, name).exists())) {
            return true;
        }
        try {
            Files.createDirectories(dataFolder.toPath());
            for (String name : FILES) {
                File old = new File(oldFolder, name);
                if (old.isFile()) Files.copy(old.toPath(), new File(dataFolder, name).toPath());
            }
            logger.log(Level.INFO, "Copied settings, zones and player data from plugins/{0}.", OLD_PLUGIN_NAME);
            return true;
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not copy data from plugins/" + OLD_PLUGIN_NAME, e);
            FILES.forEach(name -> new File(dataFolder, name).delete());
            return false;
        }
    }
}
