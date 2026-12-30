package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.yaml.snakeyaml.error.YAMLException;

import org.SSoggy.SSoggyPvP.util.Text;

/** The server's config.yml. Settings missing from it come from the config.yml inside the jar. */
public final class Config {

    private static final Map<String, Object> DEFAULTS = YamlStore.parse(bundledText());

    private final Logger logger;
    private final Map<String, Object> own;

    private Config(Map<String, Object> own, Logger logger) {
        this.own = own;
        this.logger = logger;
    }

    public static Config defaults(Logger logger) {
        return new Config(new LinkedHashMap<>(), logger);
    }

    /** Reads config.yml, creating it first if needed. Returns null when it cannot be read. */
    public static Config load(File file, Logger logger) {
        try {
            if (!file.exists()) {
                Files.createDirectories(file.toPath().toAbsolutePath().getParent());
                Files.writeString(file.toPath(), bundledText(), StandardCharsets.UTF_8);
            }
            return new Config(YamlStore.parse(Files.readString(file.toPath(), StandardCharsets.UTF_8)), logger);
        } catch (IOException | YAMLException e) {
            logger.log(Level.SEVERE, "Could not read " + file, e);
            return null;
        }
    }

    private static String bundledText() {
        try (InputStream in = Config.class.getResourceAsStream("/ssoggypvp/config.yml")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** True when the server's own file has this setting. */
    public boolean isSet(String key) {
        return find(own, key) != null;
    }

    /** Overrides one setting in memory. */
    public void set(String key, Object value) {
        int dot = key.lastIndexOf('.');
        Map<String, Object> parent = own;
        if (dot >= 0) {
            for (String part : key.substring(0, dot).split("\\.")) {
                if (!(parent.get(part) instanceof Map)) parent.put(part, new LinkedHashMap<String, Object>());
                parent = YamlStore.section(parent, part);
            }
        }
        parent.put(key.substring(dot + 1), value);
    }

    private static Object find(Map<String, Object> map, String key) {
        Object current = map;
        for (String part : key.split("\\.")) {
            if (!(current instanceof Map<?, ?> section)) return null;
            current = section.get(part);
        }
        return current;
    }

    /** The own value when it has the wanted type, else the default one. */
    private <T> T get(String key, Class<T> type) {
        Object value = find(own, key);
        if (type.isInstance(value)) return type.cast(value);
        if (value != null) {
            logger.log(Level.WARNING, "''{0}'' has the wrong kind of value in config.yml, using the default.", key);
        }
        return type.cast(find(DEFAULTS, key));
    }

    public boolean getBoolean(String key) {
        return Boolean.TRUE.equals(get(key, Boolean.class));
    }

    public long getLong(String key) {
        return readWholeNumber(key, get(key, Number.class));
    }

    private long readWholeNumber(String key, Number raw) {
        if (raw == null) return 0;
        if (!(raw instanceof Integer) && !(raw instanceof Long) && raw.doubleValue() != Math.rint(raw.doubleValue())) {
            logger.log(Level.WARNING, "''{0}'' should be a whole number in config.yml; {1} was rounded down.",
                    new Object[]{key, raw});
        }
        return raw.longValue();
    }

    /** Reads a whole number, warning and using {@code fallback} when it is below {@code min}. */
    public long getAtLeast(String key, long min, long fallback) {
        return getBetween(key, min, Long.MAX_VALUE, fallback);
    }

    /** Reads a whole number, warning and using {@code fallback} when it is outside {@code [min, max]}. */
    public long getBetween(String key, long min, long max, long fallback) {
        long value = readWholeNumber(key, get(key, Number.class));
        if (value >= min && value <= max) return value;
        logger.log(Level.WARNING, "Invalid value {0} for ''{1}'' in config.yml, using {2}.",
                new Object[]{String.valueOf(value), key, String.valueOf(fallback)});
        return fallback;
    }

    public String getString(String key) {
        Object value = find(own, key);
        if (value instanceof Map || value instanceof List) {
            logger.log(Level.WARNING, "''{0}'' has the wrong kind of value in config.yml, using the default.", key);
            value = find(DEFAULTS, key);
        } else if (value == null) {
            value = find(DEFAULTS, key);
        }
        return value == null ? "" : String.valueOf(value);
    }

    public List<String> getStringList(String key) {
        List<?> value = get(key, List.class);
        return value == null ? List.of() : value.stream().map(String::valueOf).toList();
    }

    /** The names of the settings directly inside a section. */
    public List<String> keys(String section) {
        return find(DEFAULTS, section) instanceof Map<?, ?> map ? map.keySet().stream().map(String::valueOf).toList() : List.of();
    }

    /** Reads an enum constant, warning and using {@code fallback} when the value is unknown. */
    public <E extends Enum<E>> E getEnum(String key, Class<E> type, E fallback) {
        String value = getString(key).trim();
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            logger.log(Level.WARNING, "Unknown value ''{0}'' for ''{1}'' in config.yml, using {2}.",
                    new Object[]{value, key, fallback});
            return fallback;
        }
    }

    /** Reads a text, fills in {@code placeholders} (a flat list of key/value pairs) and colors it. */
    public String text(String key, String... placeholders) {
        String text = getString(key);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace(placeholders[i], placeholders[i + 1]);
        }
        return Text.color(text);
    }
}
