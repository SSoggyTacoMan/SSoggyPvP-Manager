package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

/**
 * Fixtures are verbatim copies from git history:
 * <ul>
 *   <li>v0-initial.yml: c95b785 (initial PolarPvP config)</li>
 *   <li>v1-force-timer-debt.yml: 4ba310c (pvp-force-timer, ratio-mode debt)</li>
 *   <li>v1-force-timer-hourly.yml: 9b84dd2 (added hourly-mode keys; same file as 4ba310c)</li>
 *   <li>v1-rename-debt.yml: 59bf228 (SSoggy rename + new + legacy playtime keys)</li>
 *   <li>v2-legacy.yml: 4d887ff (v2.3.0 config before config-version existed)</li>
 * </ul>
 */
class ConfigMigratorTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-14T12:34:56Z"), ZoneOffset.UTC);

    private Logger logger;

    @TempDir
    File tempDir;

    @BeforeEach
    void setUp() {
        logger = Mockito.mock(Logger.class);
    }

    private File copyFixture(String name, String targetName) throws IOException {
        File target = new File(tempDir, targetName);
        try (InputStream in = getClass().getResourceAsStream("/fixtures/config/" + name)) {
            assertNotNull(in, "fixture missing: " + name);
            Files.copy(in, target.toPath());
        }
        return target;
    }

    private static YamlConfiguration load(File file) {
        return YamlConfiguration.loadConfiguration(file);
    }

    @Test
    void migratesInitialHistoryFixture() throws IOException {
        File config = copyFixture("v0-initial.yml", "config.yml");
        String before = Files.readString(config.toPath());

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        assertEquals(0, result.fromVersion());
        assertEquals(ConfigMigrator.CURRENT_CONFIG_VERSION, result.toVersion());
        File backup = new File(tempDir, "backups/config.yml.20261214-123456.bak");
        assertEquals(backup, result.backupFile());
        assertTrue(backup.isFile());
        assertEquals(before, Files.readString(backup.toPath()), "backup must be byte-identical to original");

        YamlConfiguration yaml = load(config);
        assertEquals(2, yaml.getInt("config-version"));
        assertEquals(60, yaml.getInt("playtime.minutes-per-cycle"));
        assertEquals(1200, yaml.getInt("playtime.forced-seconds"));
        assertFalse(yaml.isSet("playtime.hours-per-cycle"));
        assertFalse(yaml.isSet("playtime.forced-minutes"));

        String text = Files.readString(config.toPath());
        // original header and comments are preserved
        assertTrue(text.contains("#  PvPToggle Configuration"));
        assertTrue(text.contains("# How many hours of playtime trigger a forced PvP period"));
        assertTrue(text.contains("# Migrated to playtime.minutes-per-cycle"));
        assertTrue(result.moved().stream().anyMatch(m -> m.contains("hours-per-cycle"))
                || result.warnings().stream().anyMatch(w -> w.contains("hours-per-cycle")));
        verify(logger, atLeastOnce()).log(eq(Level.INFO), eq("[ConfigMigration] {0}"),
                contains("config-version"));
    }

    @Test
    void migratesCustomLegacyPlaytimeValues() throws IOException {
        File config = copyFixture("v0-initial.yml", "config.yml");
        String original = Files.readString(config.toPath())
                .replace("hours-per-cycle: 1", "hours-per-cycle: 3 # custom cycle")
                .replace("forced-minutes: 20", "forced-minutes: 7");
        Files.writeString(config.toPath(), original);

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        YamlConfiguration yaml = load(config);
        assertEquals(180, yaml.getInt("playtime.minutes-per-cycle"));
        assertEquals(420, yaml.getInt("playtime.forced-seconds"));
        String text = Files.readString(config.toPath());
        assertTrue(text.contains("hours-per-cycle: 3 # custom cycle"), "legacy custom value/comment kept in migration note");
        // unknown/custom keys are untouched
        assertTrue(text.contains("zone-wand-material: BLAZE_ROD"));
    }

    @Test
    void migratesForceTimerDebtFixtureAndWarnsAboutUnsupportedModes() throws IOException {
        File config = copyFixture("v1-force-timer-debt.yml", "config.yml");
        String original = Files.readString(config.toPath());

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        YamlConfiguration yaml = load(config);
        assertEquals(60, yaml.getInt("playtime.minutes-per-cycle"));
        assertEquals(1200, yaml.getInt("playtime.forced-seconds"));
        assertEquals(3600, yaml.getInt("playtime.max-debt-seconds"));
        assertFalse(yaml.getBoolean("playtime.solo-accumulate", true));
        assertFalse(yaml.getBoolean("playtime.solo-forced", true));
        // debt mode has no exact equivalent -> do not invent a ratio
        assertFalse(yaml.isSet("playtime.debt-ratio-seconds-per-minute"));

        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("ratio-mode 'debt'")));
        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("manual-pvp")));
        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("minimum-forced-duration")));

        String text = Files.readString(config.toPath());
        // legacy timer section and all its comments/custom values are preserved untouched
        assertTrue(text.contains("# PvP Force Timer"));
        assertTrue(text.contains("ratio-mode: debt"));
        assertTrue(text.contains("minimum-forced-duration: 20"));
        assertTrue(original.contains("debt-ratio: 5") && text.contains("debt-ratio: 5"));
    }

    @Test
    void migratesForceTimerHourlyFixture() throws IOException {
        File config = copyFixture("v1-force-timer-hourly.yml", "config.yml");
        String original = Files.readString(config.toPath());
        Files.writeString(config.toPath(), original.replace("ratio-mode: debt", "ratio-mode: hourly"));

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        YamlConfiguration yaml = load(config);
        assertEquals(20, yaml.getInt("playtime.debt-ratio-seconds-per-minute"));
        assertEquals(3600, yaml.getInt("playtime.max-debt-seconds"));
        assertFalse(yaml.getBoolean("playtime.solo-accumulate", true));
        assertFalse(yaml.getBoolean("playtime.solo-forced", true));
        assertTrue(result.warnings().stream().noneMatch(w -> w.contains("ratio-mode 'debt'")));
        assertTrue(result.moved().stream().anyMatch(m -> m.contains("hourly-forced-minutes")));
    }

    @Test
    void migratesRenameFixtureWithBothNewAndLegacyKeys() throws IOException {
        File config = copyFixture("v1-rename-debt.yml", "config.yml");
        String original = Files.readString(config.toPath());
        // custom new values must win over legacy defaults
        Files.writeString(config.toPath(), original
                .replace("  minutes-per-cycle: 60", "  minutes-per-cycle: 15")
                .replace("  forced-seconds: 1200", "  forced-seconds: 90"));

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        YamlConfiguration yaml = load(config);
        assertEquals(2, yaml.getInt("config-version"));
        assertEquals(15, yaml.getInt("playtime.minutes-per-cycle"));
        assertEquals(90, yaml.getInt("playtime.forced-seconds"));
        assertFalse(yaml.isSet("playtime.hours-per-cycle"));
        assertFalse(yaml.isSet("playtime.forced-minutes"));
        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("kept playtime.minutes-per-cycle")));

        String text = Files.readString(config.toPath());
        assertTrue(text.contains("hours-per-cycle: 1"), "retired legacy value kept as comment");
        assertTrue(text.contains("forced-minutes: 20"));
        assertTrue(text.contains("zone-exit-cooldowns"));
    }

    @Test
    void migratesLatestLegacyFixturePreservingAllOtherLines() throws IOException {
        File config = copyFixture("v2-legacy.yml", "config.yml");
        List<String> before = Files.readAllLines(config.toPath());

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        YamlConfiguration yaml = load(config);
        assertEquals(2, yaml.getInt("config-version"));
        assertEquals(60, yaml.getInt("playtime.minutes-per-cycle"));
        assertEquals(1200, yaml.getInt("playtime.forced-seconds"));
        assertEquals(10, yaml.getInt("combat-tag.seconds"));
        assertEquals("&ePvP Zone Selector", yaml.getString("zone-wand-name"));
        assertTrue(yaml.isSet("gui.title"));
        assertTrue(yaml.isSet("titles.zone-enter.title"));

        // every non-migrated line (comments, custom values, messages) survives verbatim
        String afterText = Files.readString(config.toPath());
        for (String line : before) {
            if (line.trim().equals("hours-per-cycle: 1") || line.trim().equals("forced-minutes: 20")) continue;
            assertTrue(afterText.contains(line), "line lost during migration: " + line);
        }
        assertTrue(FileTexture.hasBackup(tempDir, "config.yml"));
    }

    @Test
    void isIdempotentOnceVersionIsCurrent() throws IOException {
        File config = copyFixture("v0-initial.yml", "config.yml");
        ConfigMigrator.MigrationResult first =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);
        assertTrue(first.migrated());
        String afterFirst = Files.readString(config.toPath());

        ConfigMigrator.MigrationResult second =
                ConfigMigrator.migrate(tempDir, "config.yml", logger,
                        Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC));

        assertFalse(second.migrated());
        assertNull(second.backupFile());
        assertEquals(afterFirst, Files.readString(config.toPath()));
    }

    @Test
    void currentDefaultConfigNeedsNoMigration() {
        File resource = new File("src/main/resources/config.yml");
        assertTrue(resource.isFile());
        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(resource.getParentFile(), "config.yml", logger, FIXED_CLOCK);
        // resource config is already version 2
        assertFalse(result.migrated());
        assertEquals(2, result.fromVersion());
    }

    @Test
    void invalidYamlIsLeftUntouched() throws IOException {
        File config = new File(tempDir, "config.yml");
        String broken = "playtime:\n  minutes-per-cycle: [unclosed\n";
        Files.writeString(config.toPath(), broken, StandardCharsets.UTF_8);

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertFalse(result.migrated());
        assertEquals(broken, Files.readString(config.toPath()));
        assertFalse(new File(tempDir, "backups").exists());
        verify(logger, atLeastOnce()).log(eq(Level.WARNING), eq("[ConfigMigration] {0}"),
                contains("not valid YAML"));
    }

    @Test
    void backupNameGetsSuffixWhenTimestampCollides() throws IOException {
        File config = copyFixture("v0-initial.yml", "config.yml");
        File backups = new File(tempDir, "backups");
        assertTrue(backups.mkdirs());
        Files.writeString(new File(backups, "config.yml.20261214-123456.bak").toPath(), "old backup");

        ConfigMigrator.MigrationResult result =
                ConfigMigrator.migrate(tempDir, "config.yml", logger, FIXED_CLOCK);

        assertTrue(result.migrated());
        assertEquals("config.yml.20261214-123456-1.bak", result.backupFile().getName());
        assertEquals("old backup", Files.readString(
                new File(backups, "config.yml.20261214-123456.bak").toPath()));
    }

    /** Tiny helper to keep the assertion above readable. */
    private static final class FileTexture {
        static boolean hasBackup(File dir, String name) {
            File[] files = new File(dir, "backups").listFiles((d, n) -> n.startsWith(name + ".") && n.endsWith(".bak"));
            return files != null && files.length > 0;
        }
    }
}
