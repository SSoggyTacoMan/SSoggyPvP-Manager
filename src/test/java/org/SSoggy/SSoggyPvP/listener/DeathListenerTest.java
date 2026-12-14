package org.SSoggy.SSoggyPvP.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

class DeathListenerTest {

    private PvPTogglePlugin plugin;
    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private FileConfiguration config;
    private DeathListener listener;
    private Player victim;
    private Player killer;
    private PlayerDeathEvent event;
    private MockedStatic<Bukkit> mockedBukkit;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        pvpManager = mock(PvPManager.class);
        zoneManager = mock(ZoneManager.class);
        config = mock(FileConfiguration.class);

        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getConfig()).thenReturn(config);
        when(config.getBoolean("kill-feed.enabled", true)).thenReturn(true);

        listener = new DeathListener(plugin);

        victim = mock(Player.class);
        killer = mock(Player.class);
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location loc = new Location(world, 10, 64, -5);
        when(victim.getLocation()).thenReturn(loc);
        when(victim.getName()).thenReturn("Victim");
        when(killer.getName()).thenReturn("Killer");
        when(victim.getKiller()).thenReturn(killer);

        event = mock(PlayerDeathEvent.class);
        when(event.getEntity()).thenReturn(victim);

        mockedBukkit = mockStatic(Bukkit.class);
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
    }

    @Test
    void testPvpKillBroadcastsKillFeed() {
        when(pvpManager.isEffectivePvPEnabled(killer)).thenReturn(true);
        when(pvpManager.isEffectivePvPEnabled(victim)).thenReturn(true);
        when(pvpManager.isForcedPvP(victim)).thenReturn(false);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("Killer")));
        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("Victim")));
        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("world 10, 64, -5")), times(1));
    }

    @Test
    void testForcedDeathBroadcastsExtraAnnouncement() {
        when(pvpManager.isEffectivePvPEnabled(any(Player.class))).thenReturn(true);
        when(pvpManager.isForcedPvP(victim)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(victim.getLocation())).thenReturn(true);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("forced PvP")));
        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("zone")));
    }

    @Test
    void testEnvironmentalDeathNoBroadcast() {
        when(victim.getKiller()).thenReturn(null);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(anyString()), never());
    }

    @Test
    void testNonPvpKillNoBroadcast() {
        when(pvpManager.isEffectivePvPEnabled(killer)).thenReturn(false);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(anyString()), never());
    }

    @Test
    void testForcedEnvironmentalDeathBroadcastsAndDoesNotMutateEvent() {
        when(victim.getKiller()).thenReturn(null);
        when(pvpManager.isForcedPvP(victim)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(any())).thenReturn(false);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("forced PvP")), times(1));
        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("playtime debt")), times(1));
        mockedBukkit.verify(() -> Bukkit.broadcastMessage(contains("Killer")), never());
        verify(event).getEntity();
        verifyNoMoreInteractions(event); // no keepInventory/drops/exp mutations
    }

    @Test
    void testKillFeedDisabledNoBroadcast() {
        when(config.getBoolean("kill-feed.enabled", true)).thenReturn(false);
        listener.loadConfig();
        when(pvpManager.isEffectivePvPEnabled(any(Player.class))).thenReturn(true);

        listener.onPlayerDeath(event);

        mockedBukkit.verify(() -> Bukkit.broadcastMessage(anyString()), never());
    }
}
