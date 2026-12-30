package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

/** Reads and writes the plugin's YAML files without ever losing the previous contents. */
public final class YamlStore {

    private YamlStore() {}

    /** Parses YAML into nested maps with text keys. Empty input gives an empty map. */
    public static Map<String, Object> parse(String text) {
        LoaderOptions options = new LoaderOptions();
        options.setCodePointLimit(Integer.MAX_VALUE); // the default stops at 3 MB, about 15000 players
        Object root = new Yaml(new SafeConstructor(options)).load(text);
        if (root == null) return new LinkedHashMap<>();
        if (root instanceof Map<?, ?> map) return textKeys(map);
        throw new YAMLException("expected settings, but found only a " + root.getClass().getSimpleName());
    }

    private static Map<String, Object> textKeys(Map<?, ?> map) {
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, value) ->
                result.put(String.valueOf(key), value instanceof Map<?, ?> nested ? textKeys(nested) : value));
        return result;
    }

    /** Returns the named section, or an empty map when it is missing. */
    @SuppressWarnings("unchecked") // parse() only creates maps with text keys
    public static Map<String, Object> section(Map<String, Object> map, String key) {
        return map.get(key) instanceof Map<?, ?> section ? (Map<String, Object>) section : Map.of();
    }

    /**
     * Reads a data file. A missing file gives an empty map. An unreadable one is copied to
     * {@code <name>.broken-<timestamp>} and gives null, so a later save cannot destroy it.
     */
    public static Map<String, Object> load(File file, Logger logger) {
        if (!file.exists()) return new LinkedHashMap<>();
        try {
            return parse(Files.readString(file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException | YAMLException e) {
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
    public static boolean save(Map<String, Object> data, File file, Logger logger) {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        String text = new Yaml(new SafeConstructor(new LoaderOptions()), new Representer(options), options).dump(data);
        Path target = file.toPath();
        Path temp = target.resolveSibling(file.getName() + ".tmp");
        try {
            // renaming over a file works even when it cannot be read, and would destroy what is in it
            if (Files.exists(target) && !Files.isReadable(target)) throw new AccessDeniedException(file.getPath());
            Files.createDirectories(target.toAbsolutePath().getParent());
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) { }
            logger.log(Level.SEVERE, "Could not save " + file.getName(), e);
            return false;
        }
    }
}
