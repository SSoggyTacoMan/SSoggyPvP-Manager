package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.Platform;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStoreTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Player");
    }

    @Test
    void defaultsFollowConfigWithoutAddingAPlayer() {
        server.set("default-pvp-state", true, "scoreboard.default-on", false);
        int before = server.core.players().all().size();

        PlayerData data = server.core.players().defaults();

        assertTrue(data.isPvpEnabled());
        assertFalse(data.isScoreboardEnabled());
        assertNull(data.getName());
        assertEquals(before, server.core.players().all().size());
    }

    @Test
    void resetKeepsNameAndRestoresConfiguredDefaults() {
        server.set("default-pvp-state", true, "scoreboard.default-on", false);
        PlayerData data = server.data(player);
        data.setPvpEnabled(false);
        data.setScoreboardEnabled(true);
        data.setKills(7);
        data.setDeaths(3);
        data.setPvpDebtSeconds(90);

        server.core.players().reset(player.id());
        PlayerData reset = server.data(player);

        assertEquals("Player", reset.getName());
        assertTrue(reset.isPvpEnabled());
        assertFalse(reset.isScoreboardEnabled());
        assertEquals(0, reset.getKills());
        assertEquals(0, reset.getDeaths());
        assertEquals(0, reset.getPvpDebtSeconds());
    }

    @Test
    void saveOmitsNullNamesAndUnknownCycleProgress() throws IOException {
        PlayerData data = server.data(player);
        data.setName(null);
        Path file = folder.toPath().resolve("playerdata.yml");

        server.core.players().save();
        String saved = Files.readString(file);
        assertFalse(saved.contains("name:"), saved);
        assertFalse(saved.contains("cycle-progress-seconds:"), saved);

        data.setName("Player");
        data.setCycleProgressSeconds(0);
        server.core.players().save();
        saved = Files.readString(file);
        assertTrue(saved.contains("name: Player"), saved);
        assertTrue(saved.contains("cycle-progress-seconds: 0"), saved);
    }

    @Test
    void corruptLoadBlocksSynchronousAndAsyncSaves() throws IOException {
        Path file = folder.toPath().resolve("corrupt/playerdata.yml");
        Files.createDirectories(file.getParent());
        String broken = "players:\n  \"unclosed: {{{\n";
        Files.writeString(file, broken);
        TestServer corruptServer = new TestServer(file.getParent().toFile());
        corruptServer.core.players().get(player.id()).setPvpDebtSeconds(99);

        corruptServer.core.players().saveAsync();
        corruptServer.core.players().save();

        assertEquals(broken, Files.readString(file));
    }

    @Test
    void failedSaveCanBeRetried() throws IOException {
        Path file = folder.toPath().resolve("playerdata.yml");
        Files.createDirectories(file); // a directory makes the atomic replacement fail
        server.data(player).setPvpDebtSeconds(12);

        server.core.players().save();
        assertTrue(Files.isDirectory(file));

        Files.delete(file);
        server.core.players().save();
        assertTrue(Files.isRegularFile(file));
        assertTrue(Files.readString(file).contains("pvp-debt-seconds: 12"));
    }

    @Test
    void queuedSnapshotsAreConsistentAndStaleWritesAreIgnored() throws IOException {
        QueuedPlatform platform = new QueuedPlatform(new File(folder, "queued"));
        PvPCore core = new PvPCore(platform);
        PlayerData data = core.players().get(UUID.randomUUID());
        data.setName("Player");
        data.setPvpDebtSeconds(10);
        core.players().saveAsync();
        data.setPvpDebtSeconds(20);
        core.players().saveAsync();
        data.setPvpDebtSeconds(30); // after both snapshots, so neither save may contain it

        assertEquals(2, platform.tasks.size());
        platform.tasks.get(1).run(); // newer write finishes first
        platform.tasks.get(0).run(); // stale write must not replace it

        String saved = Files.readString(platform.folder.toPath().resolve("playerdata.yml"));
        assertTrue(saved.contains("pvp-debt-seconds: 20"), saved);
        assertFalse(saved.contains("pvp-debt-seconds: 10"), saved);
        assertFalse(saved.contains("pvp-debt-seconds: 30"), saved);
    }

    private static final class QueuedPlatform implements Platform {
        private final File folder;
        private final Logger logger = Logger.getAnonymousLogger();
        private final List<Runnable> tasks = new ArrayList<>();

        private QueuedPlatform(File folder) {
            this.folder = folder;
            logger.setUseParentHandlers(false);
        }

        @Override public String version() { return "test"; }
        @Override public File configFolder() { return folder; }
        @Override public File dataFolder() { return folder; }
        @Override public Logger logger() { return logger; }
        @Override public Collection<? extends PvPPlayer> onlinePlayers() { return List.of(); }
        @Override public UUID findOfflinePlayer(String name) { return null; }
        @Override public void broadcast(String text) { }
        @Override public void runAsync(Runnable task) { tasks.add(task); }
        @Override public void configChanged() { }
    }
}
