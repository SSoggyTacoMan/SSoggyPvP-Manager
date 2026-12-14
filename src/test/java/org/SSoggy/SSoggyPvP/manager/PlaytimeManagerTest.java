package org.SSoggy.SSoggyPvP.manager;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PlaytimeManagerTest {

    private PvPTogglePlugin plugin;
    private FileConfiguration config;
    private PvPManager pvpManager;
    private PlaytimeManager playtimeManager;
    private Player player;
    private PlayerData data;
    private final UUID playerId = UUID.randomUUID();
    private MockedStatic<Bukkit> mockedBukkit;
    private MockedStatic<MessageUtil> mockedMessageUtil;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        config = mock(FileConfiguration.class);
        pvpManager = mock(PvPManager.class);
        Logger logger = mock(Logger.class);

        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(logger);
        when(plugin.getPvPManager()).thenReturn(pvpManager);

        // explicit defaults (mockito returns 0/false for unstubbed primitives, so stub everything)
        when(config.getInt("playtime.minutes-per-cycle", -1)).thenReturn(1); // 60s cycle
        when(config.getInt("playtime.hours-per-cycle", 1)).thenReturn(1);
        when(config.getInt("playtime.debt-ratio-seconds-per-minute", -1)).thenReturn(-1);
        when(config.getInt("playtime.forced-seconds", -1)).thenReturn(30);
        when(config.getInt("playtime.forced-minutes", 20)).thenReturn(20);
        when(config.getLong("playtime.max-debt-seconds", 0)).thenReturn(0L);
        when(config.getBoolean("playtime.solo-accumulate", true)).thenReturn(true);
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(false);
        when(config.getBoolean("playtime.announce-debt", true)).thenReturn(true);
        when(config.getBoolean("playtime.actionbar-countdown", true)).thenReturn(false);
        when(config.getLong("playtime.chat-reminder-interval", 0)).thenReturn(0L);
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(false);

        player = mock(Player.class);
        data = new PlayerData();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(false);
        when(pvpManager.getPlayerData(playerId)).thenReturn(data);

        playtimeManager = new PlaytimeManager(plugin);

        mockedBukkit = mockStatic(Bukkit.class);
        mockedBukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(player));

        mockedMessageUtil = mockStatic(MessageUtil.class);
        mockedMessageUtil.when(() -> MessageUtil.formatTime(anyLong())).thenReturn("10s");
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
        mockedMessageUtil.close();
    }

    @Test
    void testCycleMilestoneAddsDebt() {
        data.setTotalPlaytimeSeconds(59); // one second short of the 60s cycle

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(60, data.getTotalPlaytimeSeconds());
        assertEquals(1, data.getProcessedCycles());
        assertEquals(30, data.getPvpDebtSeconds()); // solo-forced=false and 1 player online -> no decrement
        mockedMessageUtil.verify(() -> MessageUtil.send(eq(player), contains("Forced PvP activated")));
    }

    @Test
    void testDebtDecrementsAndEndsWhenSoloForced() {
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(true);
        playtimeManager.loadConfigValues();
        data.setPvpDebtSeconds(2);

        playtimeManager.updatePlayerTimesAndDebt();
        assertEquals(1, data.getPvpDebtSeconds());

        playtimeManager.updatePlayerTimesAndDebt();
        assertEquals(0, data.getPvpDebtSeconds());
        mockedMessageUtil.verify(() -> MessageUtil.send(eq(player), contains("ended")));
    }

    @Test
    void testMaxDebtCap() {
        when(config.getLong("playtime.max-debt-seconds", 0)).thenReturn(10L);
        when(config.getInt("playtime.forced-seconds", -1)).thenReturn(1200);
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(59);

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(10, data.getPvpDebtSeconds()); // capped instead of 1200
    }

    @Test
    void testDebtRatioPerMinute() {
        when(config.getInt("playtime.minutes-per-cycle", -1)).thenReturn(60); // 3600s cycle
        when(config.getInt("playtime.debt-ratio-seconds-per-minute", -1)).thenReturn(5); // 5s debt per minute
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(3599);

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(60 * 5, data.getPvpDebtSeconds()); // 60 minutes * 5s ratio
    }

    @Test
    void testNewPlayerGraceSkipsDebt() {
        when(config.getInt("playtime.new-player-grace-minutes", 0)).thenReturn(2); // 120s grace
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(59); // 60s cycle

        playtimeManager.updatePlayerTimesAndDebt(); // playtime -> 60, cycle crossed, but 60 < 120 grace

        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, data.getProcessedCycles()); // cycle consumed without debt
    }

    @Test
    void testDebtAppliesAfterGraceExpires() {
        when(config.getInt("playtime.new-player-grace-minutes", 0)).thenReturn(2); // 120s grace
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(59);

        playtimeManager.updatePlayerTimesAndDebt(); // playtime -> 60, cycle 1 crossed during grace
        assertEquals(0, data.getPvpDebtSeconds());

        data.setTotalPlaytimeSeconds(119);
        playtimeManager.updatePlayerTimesAndDebt(); // playtime -> 120, cycle 2 crossed, grace over

        assertEquals(30, data.getPvpDebtSeconds()); // exactly one new cycle past the grace period
    }

    @Test
    void testBypassSkipsDebt() {
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(true);
        data.setTotalPlaytimeSeconds(59);

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(0, data.getPvpDebtSeconds());
        mockedMessageUtil.verify(() -> MessageUtil.send(any(), anyString()), never());
    }

    @Test
    void testNoAccumulateWhenSoloAndDisabled() {
        when(config.getBoolean("playtime.solo-accumulate", true)).thenReturn(false);
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(10);

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(10, data.getTotalPlaytimeSeconds()); // 1 player online, solo-accumulate=false -> no gain
    }

    @Test
    void testNoAnnounceWhenDebtDoesNotIncrease() {
        // ratio 0 -> milestones add no debt -> no announcement/sound/title
        when(config.getInt("playtime.debt-ratio-seconds-per-minute", -1)).thenReturn(0);
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(59);

        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(0, data.getPvpDebtSeconds());
        assertEquals(1, data.getProcessedCycles());
        mockedMessageUtil.verify(() -> MessageUtil.send(any(), anyString()), never());
    }

    @Test
    void testNoSecondAnnounceWhenCapped() {
        when(config.getLong("playtime.max-debt-seconds", 0)).thenReturn(10L);
        when(config.getInt("playtime.forced-seconds", -1)).thenReturn(1200);
        playtimeManager.loadConfigValues();
        data.setTotalPlaytimeSeconds(59);

        playtimeManager.updatePlayerTimesAndDebt(); // debt capped at 10, announced once
        assertEquals(10, data.getPvpDebtSeconds());

        data.setTotalPlaytimeSeconds(119);
        playtimeManager.updatePlayerTimesAndDebt(); // would be 1210, still capped at 10

        assertEquals(10, data.getPvpDebtSeconds());
        // exactly one announcement (the initial activation), no "extended" spam
        mockedMessageUtil.verify(() -> MessageUtil.send(eq(player), contains("Forced PvP activated")), times(1));
        mockedMessageUtil.verify(() -> MessageUtil.send(any(), contains("extended")), never());
    }

    @Test
    void testBossBarRemovedWhenDisabledAfterReload() {
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(true);
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(true);
        playtimeManager.loadConfigValues();

        BossBar bar = mock(BossBar.class);
        mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                .thenReturn(bar);

        data.setPvpDebtSeconds(100);
        playtimeManager.updatePlayerTimesAndDebt();
        verify(bar).addPlayer(player);

        // admin disables boss bars and reloads -> bar must disappear on next tick
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(false);
        playtimeManager.loadConfigValues();
        playtimeManager.updatePlayerTimesAndDebt();

        verify(bar).removeAll();
    }

    @Test
    void testBossBarAppearanceReappliedAfterReload() {
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(true);
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(true);
        when(config.getString("playtime.bossbar.color")).thenReturn("BLUE");
        playtimeManager.loadConfigValues();

        BossBar bar = mock(BossBar.class);
        mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                .thenReturn(bar);

        data.setPvpDebtSeconds(100);
        playtimeManager.updatePlayerTimesAndDebt();

        // reload with a different color -> existing bar gets the new appearance
        when(config.getString("playtime.bossbar.color")).thenReturn("GREEN");
        playtimeManager.loadConfigValues();
        playtimeManager.updatePlayerTimesAndDebt();

        verify(bar, atLeastOnce()).setColor(BarColor.GREEN);
        verify(bar, atLeastOnce()).setStyle(any(BarStyle.class));
    }

    @Test
    void testBossBarCreatedWhileInDebtAndRemovedWhenDone() {
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(true);
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(true);
        playtimeManager.loadConfigValues();

        BossBar bar = mock(BossBar.class);
        mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                .thenReturn(bar);

        data.setPvpDebtSeconds(5);
        playtimeManager.updatePlayerTimesAndDebt();

        verify(bar).addPlayer(player);
        verify(bar).setProgress(anyDouble());
        verify(bar, never()).removeAll();

        data.setPvpDebtSeconds(1);
        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(0, data.getPvpDebtSeconds());
        verify(bar).removeAll();
    }

    @Test
    void testConfigReloadMidDebtPreservesDebt() {
        data.setTotalPlaytimeSeconds(30);
        data.setPvpDebtSeconds(45);

        playtimeManager.loadConfigValues();
        playtimeManager.updatePlayerTimesAndDebt();

        assertEquals(45, data.getPvpDebtSeconds(), "reload must not clear active debt");
        assertEquals(31, data.getTotalPlaytimeSeconds());
    }

    @Test
    void testNegativeAndNaNConfigValuesUseSafeFallbacks() throws Exception {
        YamlConfiguration realConfig = new YamlConfiguration();
        realConfig.loadFromString("""
                playtime:
                  minutes-per-cycle: .NaN
                  forced-seconds: -5
                  debt-ratio-seconds-per-minute: -7
                  max-debt-seconds: -10
                  chat-reminder-interval: -3
                  new-player-grace-minutes: -2
                save-interval: -4
                """);
        PvPTogglePlugin realPlugin = mock(PvPTogglePlugin.class);
        Logger realLogger = mock(Logger.class);
        when(realPlugin.getConfig()).thenReturn(realConfig);
        when(realPlugin.getLogger()).thenReturn(realLogger);

        PlaytimeManager manager = new PlaytimeManager(realPlugin);

        assertEquals(3600, manager.getCycleSeconds());
        assertEquals(1200, manager.getForcedDebtSeconds());
        assertEquals(0, manager.getNewPlayerGraceSeconds());
        assertEquals(1, manager.getSaveIntervalMinutes());
        assertEquals(0, manager.getDebtSettings().maxDebtSeconds());
        assertEquals(0, manager.getDebtSettings().chatReminderIntervalSeconds());
    }

    @Test
    void testHandleQuitRemovesBossBar() {
        when(config.getBoolean("playtime.bossbar.enabled", true)).thenReturn(true);
        when(config.getBoolean("playtime.solo-forced", false)).thenReturn(true);
        playtimeManager.loadConfigValues();

        BossBar bar = mock(BossBar.class);
        mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                .thenReturn(bar);

        data.setPvpDebtSeconds(100);
        playtimeManager.updatePlayerTimesAndDebt();
        verify(bar).addPlayer(player);

        playtimeManager.handleQuit(playerId);
        verify(bar).removeAll();
    }
}
