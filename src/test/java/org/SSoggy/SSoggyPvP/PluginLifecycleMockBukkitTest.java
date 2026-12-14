package org.SSoggy.SSoggyPvP;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.WorldMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicReference;

import be.seeseemelk.mockbukkit.scheduler.BukkitSchedulerMock;

import static org.junit.jupiter.api.Assertions.*;

class PluginLifecycleMockBukkitTest {

    private ServerMock server;
    private PvPTogglePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addWorld(new WorldMock());
        plugin = MockBukkit.load(PvPTogglePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private boolean runAsyncReloadAndWait() {
        AtomicReference<Boolean> result = new AtomicReference<>();
        boolean started = plugin.reloadPluginConfigAsync(result::set);
        assertTrue(started, "reload should start");
        BukkitSchedulerMock scheduler = server.getScheduler();
        scheduler.waitAsyncTasksFinished();
        scheduler.performOneTick();
        assertNotNull(result.get(), "reload callback must run on main thread");
        return result.get();
    }

    @Test
    void reloadAndDisableEnableKeepDebtPersisted() throws Exception {
        PlayerMock player = server.addPlayer("DebtPlayer");
        plugin.getPvPManager().getPlayerData(player.getUniqueId()).setPvpDebtSeconds(500);

        // change the on-disk config and verify the async reload applies it on the main thread
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        String original = Files.readString(configFile.toPath(), StandardCharsets.UTF_8);
        Files.writeString(configFile.toPath(),
                original.replace("minutes-per-cycle: 60", "minutes-per-cycle: 5"),
                StandardCharsets.UTF_8);

        assertTrue(runAsyncReloadAndWait());
        assertEquals(300, plugin.getPlaytimeManager().getCycleSeconds());
        assertEquals(500, plugin.getPvPManager().getPlayerData(player.getUniqueId()).getPvpDebtSeconds());

        server.getPluginManager().disablePlugin(plugin);
        assertFalse(plugin.isEnabled());

        server.getPluginManager().enablePlugin(plugin);
        assertTrue(plugin.isEnabled());
        assertEquals(500, plugin.getPvPManager().getPlayerData(player.getUniqueId()).getPvpDebtSeconds(),
                "debt must survive disable/enable (restart mid-debt)");
    }

    @Test
    void asyncReloadWithInvalidYamlReportsFailureAndKeepsActiveConfig() throws Exception {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        int beforeCycle = (int) plugin.getPlaytimeManager().getCycleSeconds();

        Files.writeString(configFile.toPath(), "playtime: [broken\n", StandardCharsets.UTF_8);
        assertFalse(runAsyncReloadAndWait(), "invalid YAML must report failure");
        assertEquals(beforeCycle, plugin.getPlaytimeManager().getCycleSeconds(),
                "failed reload must not swap in a broken config");
        assertEquals(beforeCycle / 60, plugin.getConfig().getInt("playtime.minutes-per-cycle"));
    }

    @Test
    void asyncReloadRejectsConcurrentRuns() {
        AtomicReference<Boolean> first = new AtomicReference<>();
        assertTrue(plugin.reloadPluginConfigAsync(first::set));
        // second request while the first async task is in flight (before main task runs)
        assertFalse(plugin.reloadPluginConfigAsync(success -> { }));
        server.getScheduler().waitAsyncTasksFinished();
        server.getScheduler().performOneTick();
        assertTrue(Boolean.TRUE.equals(first.get()));
        assertTrue(plugin.reloadPluginConfigAsync(success -> { }));
        server.getScheduler().waitAsyncTasksFinished();
        server.getScheduler().performOneTick();
    }
}
