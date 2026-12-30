package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Remembers which admin changed what, in admin.log. */
public final class AdminLog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_BYTES = 1024 * 1024;

    private final File file;
    private final Logger logger;

    public AdminLog(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void add(String admin, String action) {
        try {
            Files.createDirectories(file.toPath().toAbsolutePath().getParent());
            if (file.length() > MAX_BYTES) {
                Files.move(file.toPath(), file.toPath().resolveSibling(file.getName() + ".1"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
            Files.writeString(file.toPath(), LocalDateTime.now().format(TIME) + " " + admin + ": " + action + "\n",
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not write " + file.getName(), e);
        }
    }

    /** The newest entries, oldest first. */
    public List<String> last(int count) {
        if (count <= 0 || !file.exists()) return List.of();
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            return lines.subList(Math.max(0, lines.size() - count), lines.size());
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not read " + file.getName(), e);
            return List.of();
        }
    }
}
