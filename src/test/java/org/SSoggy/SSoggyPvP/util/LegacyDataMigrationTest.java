package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LegacyDataMigrationTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    @TempDir
    Path plugins;
    private Path oldFolder;
    private Path newFolder;

    @BeforeEach
    void setUp() throws IOException {
        oldFolder = Files.createDirectory(plugins.resolve("PolarPvP-Manager"));
        newFolder = plugins.resolve("SSoggyPvP-Manager");
        Files.writeString(oldFolder.resolve("zones.yml"), "old zones");
        Files.writeString(oldFolder.resolve("playerdata.yml"), "old players");
    }

    @Test
    void copiesOnFirstStartAndKeepsTheOriginals() throws IOException {
        LegacyDataMigration.run(newFolder.toFile(), LOGGER);
        assertEquals("old zones", Files.readString(newFolder.resolve("zones.yml")));
        assertEquals("old players", Files.readString(newFolder.resolve("playerdata.yml")));
        assertFalse(Files.exists(newFolder.resolve("config.yml")));
        assertTrue(Files.exists(oldFolder.resolve("zones.yml")));
    }

    @Test
    void failedCopyLeavesNothingBehindAndIsRetried() throws IOException {
        Files.writeString(oldFolder.resolve("config.yml"), "old config");
        Path players = oldFolder.resolve("playerdata.yml");
        assumeTrue(players.toFile().setReadable(false) && !players.toFile().canRead(), "needs file permissions");

        assertFalse(LegacyDataMigration.run(newFolder.toFile(), LOGGER));
        assertArrayEquals(new String[0], newFolder.toFile().list());

        assertTrue(players.toFile().setReadable(true));
        assertTrue(LegacyDataMigration.run(newFolder.toFile(), LOGGER));
        assertEquals("old players", Files.readString(newFolder.resolve("playerdata.yml")));
    }

    @Test
    void neverTouchesAnInstallationThatIsAlreadyInUse() throws IOException {
        Files.createDirectory(newFolder);
        Files.writeString(newFolder.resolve("config.yml"), "new");
        LegacyDataMigration.run(newFolder.toFile(), LOGGER);
        assertArrayEquals(new String[]{"config.yml"}, newFolder.toFile().list());
    }

    @Test
    void doesNothingOnAFreshServer(@TempDir File empty) {
        LegacyDataMigration.run(new File(empty, "SSoggyPvP-Manager"), LOGGER);
        assertArrayEquals(new String[0], empty.list());
    }
}
