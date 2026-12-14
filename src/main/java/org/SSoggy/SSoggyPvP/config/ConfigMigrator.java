package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Upgrades legacy config.yml files in place while preserving comments and unknown/custom keys.
 *
 * <p>The file is edited line-by-line instead of being re-serialized with YamlConfiguration,
 * because Bukkit's YAML writer discards comments. Every migration first writes a timestamped
 * backup next to the original file.</p>
 */
public final class ConfigMigrator {

    public static final int CURRENT_CONFIG_VERSION = 2;

    private static final DateTimeFormatter BACKUP_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private ConfigMigrator() {}

    public record MigrationResult(
            boolean migrated,
            int fromVersion,
            int toVersion,
            File backupFile,
            List<String> moved,
            List<String> warnings) {

        static MigrationResult noop(int version) {
            return new MigrationResult(false, version, version, null, List.of(), List.of());
        }
    }

    public static MigrationResult migrate(File dataFolder, String filename, Logger logger) {
        return migrate(dataFolder, filename, logger, Clock.systemUTC());
    }

    public static MigrationResult migrate(File dataFolder, String filename, Logger logger, Clock clock) {
        Objects.requireNonNull(clock, "clock");
        if (dataFolder == null || filename == null) return MigrationResult.noop(0);

        File file = new File(dataFolder, filename);
        if (!file.isFile()) return MigrationResult.noop(0);

        String original;
        try {
            original = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logWarning(logger, "Could not read " + filename + " for migration: " + e.getMessage());
            return MigrationResult.noop(0);
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(original);
        } catch (Exception e) {
            logWarning(logger, "Config migration skipped: " + filename
                    + " is not valid YAML (" + e.getMessage() + "); file left untouched.");
            return MigrationResult.noop(0);
        }

        int fromVersion = Math.max(0, yaml.getInt("config-version", 0));
        if (fromVersion >= CURRENT_CONFIG_VERSION) return MigrationResult.noop(fromVersion);

        File backupFile;
        try {
            backupFile = createBackup(dataFolder, filename, file, clock);
        } catch (IOException e) {
            logWarning(logger, "Config migration skipped: could not create backup for " + filename
                    + " (" + e.getMessage() + "); file left untouched.");
            return MigrationResult.noop(fromVersion);
        }

        boolean crlf = original.contains("\r\n");
        String normalized = original.replace("\r\n", "\n").replace("\r", "\n");
        List<String> lines = new ArrayList<>(Arrays.asList(normalized.split("\n", -1)));
        List<String> moved = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        migratePlaytimeLegacy(lines, yaml, moved, warnings);
        migrateForceTimer(lines, yaml, moved, warnings);
        setConfigVersion(lines, yaml, CURRENT_CONFIG_VERSION);

        String separator = crlf ? "\r\n" : "\n";
        try {
            Files.writeString(file.toPath(), String.join(separator, lines), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logWarning(logger, "Failed to write migrated " + filename + ": " + e.getMessage());
            return new MigrationResult(false, fromVersion, fromVersion, backupFile, List.of(), warnings);
        }

        logInfo(logger, "Migrated " + filename + " from config-version " + fromVersion
                + " to " + CURRENT_CONFIG_VERSION + "; backup: " + backupFile.getPath());
        for (String move : moved) logInfo(logger, "  moved: " + move);
        for (String warning : warnings) logWarning(logger, "  note: " + warning);

        return new MigrationResult(true, fromVersion, CURRENT_CONFIG_VERSION,
                backupFile, List.copyOf(moved), List.copyOf(warnings));
    }

    private static void migratePlaytimeLegacy(List<String> lines, YamlConfiguration yaml,
                                              List<String> moved, List<String> warnings) {
        migrateScaledLegacy(lines, yaml,
                "playtime.hours-per-cycle", "playtime.minutes-per-cycle", 60L,
                moved, warnings);
        migrateScaledLegacy(lines, yaml,
                "playtime.forced-minutes", "playtime.forced-seconds", 60L,
                moved, warnings);
    }

    private static void migrateScaledLegacy(List<String> lines, YamlConfiguration yaml,
                                            String oldPath, String newPath, long multiplier,
                                            List<String> moved, List<String> warnings) {
        int oldIdx = findLine(lines, splitPath(oldPath));
        if (oldIdx < 0) return;

        Long oldValue = rawLong(yaml, oldPath);
        if (oldValue == null || oldValue <= 0) {
            warnings.add("Legacy " + oldPath + " has no valid positive number; left untouched");
            return;
        }

        int newIdx = findLine(lines, splitPath(newPath));
        if (newIdx >= 0) {
            commentOut(lines, oldIdx, newPath + " is already set");
            warnings.add("Both " + oldPath + " and " + newPath + " were present; kept "
                    + newPath + "=" + formatValue(yaml.get(newPath))
                    + ", retired legacy " + oldPath + "=" + oldValue);
            return;
        }

        long converted = oldValue * multiplier;
        replaceLegacyLine(lines, oldIdx, newPath, converted,
                "Migrated to " + newPath + " (config-version " + CURRENT_CONFIG_VERSION + ")");
        moved.add(oldPath + "=" + oldValue + " -> " + newPath + "=" + converted);
    }

    private static void migrateForceTimer(List<String> lines, YamlConfiguration yaml,
                                          List<String> moved, List<String> warnings) {
        if (!yaml.isConfigurationSection("pvp-force-timer")) return;

        boolean enabled = !yaml.isSet("pvp-force-timer.enabled")
                || yaml.getBoolean("pvp-force-timer.enabled", true);
        if (!enabled) {
            warnings.add("pvp-force-timer.enabled=false; legacy section preserved but not read by this version");
            return;
        }

        String mode = yaml.getString("pvp-force-timer.ratio-mode", "debt");
        Long hourlyMinutes = rawLong(yaml, "pvp-force-timer.hourly-forced-minutes");

        if ("hourly".equalsIgnoreCase(mode)) {
            if (hourlyMinutes != null && hourlyMinutes >= 0) {
                // X minutes of forced PvP per 60 minutes of playtime == X seconds of debt per minute played
                insertDerived(lines, yaml, "playtime", "debt-ratio-seconds-per-minute",
                        hourlyMinutes, "pvp-force-timer.hourly-forced-minutes",
                        moved, warnings);
            } else {
                warnings.add("pvp-force-timer.hourly-forced-minutes missing/invalid; "
                        + "playtime.debt-ratio-seconds-per-minute left at default");
            }
        } else if ("debt".equalsIgnoreCase(mode)) {
            warnings.add("pvp-force-timer ratio-mode 'debt' tracked PvP-off time and has no exact "
                    + "equivalent in config-version 2; not converted (left unmigrated)");
            if (yaml.isSet("pvp-force-timer.debt-ratio")) {
                warnings.add("pvp-force-timer.debt-ratio is not migrated; set playtime.debt-ratio-seconds-per-minute manually if desired");
            }
        } else {
            warnings.add("Unknown pvp-force-timer.ratio-mode '" + mode + "'; timer settings not converted");
        }

        Long maxDebtMinutes = rawLong(yaml, "pvp-force-timer.max-debt");
        if (maxDebtMinutes != null && maxDebtMinutes >= 0) {
            insertDerived(lines, yaml, "playtime", "max-debt-seconds",
                    maxDebtMinutes * 60L, "pvp-force-timer.max-debt",
                    moved, warnings);
        }

        Boolean soloServer = rawBoolean(yaml, "pvp-force-timer.exemptions.solo-server");
        if (Boolean.TRUE.equals(soloServer)) {
            insertDerived(lines, yaml, "playtime", "solo-accumulate", false,
                    "pvp-force-timer.exemptions.solo-server=true", moved, warnings);
            insertDerived(lines, yaml, "playtime", "solo-forced", false,
                    "pvp-force-timer.exemptions.solo-server=true", moved, warnings);
        } else if (Boolean.FALSE.equals(soloServer)) {
            insertDerived(lines, yaml, "playtime", "solo-accumulate", true,
                    "pvp-force-timer.exemptions.solo-server=false", moved, warnings);
            insertDerived(lines, yaml, "playtime", "solo-forced", true,
                    "pvp-force-timer.exemptions.solo-server=false", moved, warnings);
        }

        if (yaml.isSet("pvp-force-timer.exemptions.manual-pvp")) {
            warnings.add("pvp-force-timer.exemptions.manual-pvp has no equivalent in config-version 2 and is not migrated");
        }
        if (yaml.isSet("pvp-force-timer.exemptions.forced-zones")) {
            warnings.add("pvp-force-timer.exemptions.forced-zones has no equivalent in config-version 2 and is not migrated");
        }
        if (yaml.isSet("pvp-force-timer.minimum-forced-duration")) {
            warnings.add("pvp-force-timer.minimum-forced-duration has no equivalent in config-version 2 and is not migrated");
        }
    }

    private static void insertDerived(List<String> lines, YamlConfiguration yaml,
                                      String parentPath, String leafKey, Object value,
                                      String source, List<String> moved, List<String> warnings) {
        String fullPath = parentPath + "." + leafKey;
        if (findLine(lines, splitPath(fullPath)) >= 0) {
            warnings.add("Existing " + fullPath + "=" + formatValue(yaml.get(fullPath))
                    + " kept; legacy " + source + " not applied");
            return;
        }
        insertUnderSection(lines, parentPath, leafKey, value,
                "migrated from " + source + " (config-version " + CURRENT_CONFIG_VERSION + ")");
        moved.add(source + " -> " + fullPath + "=" + formatValue(value));
    }

    private static void setConfigVersion(List<String> lines, YamlConfiguration yaml, int version) {
        int idx = findLine(lines, List.of("config-version"));
        if (idx >= 0) {
            String indent = leadingWhitespace(lines.get(idx));
            String comment = inlineComment(lines.get(idx));
            lines.set(idx, indent + "config-version: " + version + (comment == null ? "" : "  " + comment));
            return;
        }
        int insertAt = 0;
        while (insertAt < lines.size()) {
            String trimmed = lines.get(insertAt).stripLeading();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) break;
            insertAt++;
        }
        // insert after the leading comment header / blank lines, before first key
        lines.add(insertAt, "config-version: " + version);
        lines.add(insertAt + 1, "");
    }

    private static File createBackup(File dataFolder, String filename, File source, Clock clock)
            throws IOException {
        Path backupDir = new File(dataFolder, "backups").toPath();
        Files.createDirectories(backupDir);
        String stamp = ZonedDateTime.now(clock).format(BACKUP_TIMESTAMP);
        Path backup = backupDir.resolve(filename + "." + stamp + ".bak");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = backupDir.resolve(filename + "." + stamp + "-" + suffix + ".bak");
            suffix++;
        }
        Files.copy(source.toPath(), backup, StandardCopyOption.COPY_ATTRIBUTES);
        return backup.toFile();
    }

    private static void replaceLegacyLine(List<String> lines, int idx, String newPath,
                                          Object value, String note) {
        String oldLine = lines.get(idx);
        String indent = leadingWhitespace(oldLine);
        String oldTrimmed = oldLine.stripLeading();
        String comment = inlineComment(oldLine);
        lines.set(idx, indent + "# " + note + ": " + oldTrimmed);
        String leafKey = newPath.contains(".")
                ? newPath.substring(newPath.lastIndexOf('.') + 1)
                : newPath;
        lines.add(idx + 1, indent + leafKey + ": " + formatValue(value)
                + (comment == null ? "" : "  " + comment));
    }

    private static void commentOut(List<String> lines, int idx, String why) {
        String line = lines.get(idx);
        String indent = leadingWhitespace(line);
        String trimmed = line.stripLeading();
        if (trimmed.startsWith("#")) return;
        lines.set(idx, indent + "# Legacy ignored during config-version " + CURRENT_CONFIG_VERSION
                + " migration (" + why + "): " + trimmed);
    }

    private static void insertUnderSection(List<String> lines, String parentPath, String leafKey,
                                           Object value, String note) {
        List<String> parent = splitPath(parentPath);
        int parentIdx = findLine(lines, parent);
        if (parentIdx < 0) {
            lines.add("");
            lines.add(parentPath + ":");
            lines.add("  " + leafKey + ": " + formatValue(value)
                    + (note == null ? "" : "  # " + note));
            return;
        }

        int parentIndent = leadingWhitespace(lines.get(parentIdx)).length();
        int childIndent = parentIndent + 2;
        int lastChild = parentIdx;
        for (int i = parentIdx + 1; i < lines.size(); i++) {
            String raw = lines.get(i);
            String trimmed = raw.stripLeading();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int indent = raw.length() - trimmed.length();
            if (indent <= parentIndent) break;
            if (childIndent == parentIndent + 2) childIndent = indent;
            lastChild = i;
        }
        String indent = " ".repeat(childIndent);
        lines.add(lastChild + 1, indent + leafKey + ": " + formatValue(value)
                + (note == null ? "" : "  # " + note));
    }

    private static int findLine(List<String> lines, List<String> path) {
        List<String> stackKeys = new ArrayList<>();
        List<Integer> stackIndents = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String trimmed = raw.stripLeading();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-")) continue;
            int colon = trimmed.indexOf(':');
            if (colon <= 0) continue;
            int indent = raw.length() - trimmed.length();
            String key = trimmed.substring(0, colon).trim();
            while (!stackIndents.isEmpty() && stackIndents.get(stackIndents.size() - 1) >= indent) {
                stackIndents.remove(stackIndents.size() - 1);
                stackKeys.remove(stackKeys.size() - 1);
            }
            stackIndents.add(indent);
            stackKeys.add(key);
            if (stackKeys.size() == path.size() && stackKeys.equals(path)) return i;
        }
        return -1;
    }

    private static List<String> splitPath(String path) {
        return Arrays.asList(path.split("\\."));
    }

    private static String leadingWhitespace(String line) {
        int i = 0;
        while (i < line.length() && Character.isWhitespace(line.charAt(i))) i++;
        return line.substring(0, i);
    }

    /** Returns the inline comment (including '#') on a key line, or null when there is none. */
    private static String inlineComment(String line) {
        boolean single = false;
        boolean dbl = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\'' && !dbl) single = !single;
            else if (c == '"' && !single) dbl = !dbl;
            else if (c == '#' && !single && !dbl) {
                // '#' only starts a comment when at line start or preceded by whitespace
                if (i == 0 || Character.isWhitespace(line.charAt(i - 1))) {
                    return line.substring(i).stripTrailing();
                }
            }
        }
        return null;
    }

    private static Long rawLong(YamlConfiguration yaml, String path) {
        if (!yaml.isSet(path)) return null;
        Object raw = yaml.get(path);
        if (raw instanceof Number number) return number.longValue();
        if (raw instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static Boolean rawBoolean(YamlConfiguration yaml, String path) {
        if (!yaml.isSet(path)) return null;
        Object raw = yaml.get(path);
        if (raw instanceof Boolean b) return b;
        if (raw instanceof String s) {
            if (s.equalsIgnoreCase("true")) return true;
            if (s.equalsIgnoreCase("false")) return false;
        }
        return null;
    }

    private static String formatValue(Object value) {
        if (value instanceof Number || value instanceof Boolean) return String.valueOf(value);
        if (value == null) return "null";
        String s = String.valueOf(value);
        if (s.contains(":") || s.contains("#") || s.contains("\n") || s.isBlank()) {
            return "\"" + s.replace("\"", "\\\"") + "\"";
        }
        return s;
    }

    private static void logInfo(Logger logger, String message) {
        if (logger != null) logger.log(Level.INFO, "[ConfigMigration] {0}", message);
    }

    private static void logWarning(Logger logger, String message) {
        if (logger != null) logger.log(Level.WARNING, "[ConfigMigration] {0}", message);
    }
}
