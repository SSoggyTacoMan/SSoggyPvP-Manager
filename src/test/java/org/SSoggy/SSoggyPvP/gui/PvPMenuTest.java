package org.SSoggy.SSoggyPvP.gui;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PvPMenuTest {

    private PvPTogglePlugin plugin;
    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private PlaytimeManager playtimeManager;
    private FileConfiguration config;
    private Player player;
    private PlayerData data;
    private Inventory inv;
    private MockedStatic<Bukkit> mockedBukkit;
    private final UUID playerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        pvpManager = mock(PvPManager.class);
        zoneManager = mock(ZoneManager.class);
        playtimeManager = mock(PlaytimeManager.class);
        config = mock(FileConfiguration.class);

        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getPlaytimeManager()).thenReturn(playtimeManager);
        when(plugin.getConfig()).thenReturn(config);

        player = mock(Player.class);
        data = new PlayerData();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(mock(Location.class));
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(false);
        when(pvpManager.getPlayerData(playerId)).thenReturn(data);
        when(pvpManager.isEffectivePvPEnabled(player)).thenReturn(false);
        when(pvpManager.isForcedPvP(player)).thenReturn(false);
        when(zoneManager.getZoneAt(any())).thenReturn(null);
        when(playtimeManager.getCycleSeconds()).thenReturn(3600L);

        inv = mock(Inventory.class);
        mockedBukkit = mockStatic(Bukkit.class);
        mockedBukkit.when(() -> Bukkit.createInventory(any(), anyInt(), anyString())).thenReturn(inv);
        ItemFactory factory = mock(ItemFactory.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(factory.getItemMeta(any(Material.class))).thenReturn(meta);
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(factory);
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
    }

    @Test
    void testOpenBuildsAllSlotsAndOpens() {
        PvPMenu.open(plugin, player);

        verify(inv).setItem(eq(PvPMenu.SLOT_TOGGLE), argThat((ItemStack i) -> i.getType() == Material.RED_DYE));
        verify(inv).setItem(eq(PvPMenu.SLOT_INFO), argThat((ItemStack i) -> i.getType() == Material.PAPER));
        verify(inv).setItem(eq(PvPMenu.SLOT_ZONE), argThat((ItemStack i) -> i.getType() == Material.COMPASS));
        verify(inv).setItem(eq(PvPMenu.SLOT_CLOSE), argThat((ItemStack i) -> i.getType() == Material.BARRIER));
        verify(player).openInventory(inv);
    }

    @Test
    void testToggleItemReflectsState() {
        data.setPvpEnabled(true);
        PvPMenu.open(plugin, player);
        verify(inv).setItem(eq(PvPMenu.SLOT_TOGGLE), argThat((ItemStack i) -> i.getType() == Material.LIME_DYE));
    }

    @Test
    void testZoneSlotShowsZoneWhenInside() {
        PvPZone zone = new PvPZone("arena", "world", new PvPZone.Corners(0, 0, 0, 10, 10, 10));
        when(zoneManager.getZoneAt(any())).thenReturn(zone);

        PvPMenu.open(plugin, player);

        verify(inv).setItem(eq(PvPMenu.SLOT_ZONE), argThat((ItemStack i) -> i.getType() == Material.COMPASS));
    }

    @Test
    void testIsMenu() {
        PvPMenuHolder holder = new PvPMenuHolder(playerId);
        Inventory menuInv = mock(Inventory.class);
        when(menuInv.getHolder()).thenReturn(holder);
        assertTrue(PvPMenu.isMenu(menuInv));
        assertFalse(PvPMenu.isMenu(inv));
        assertFalse(PvPMenu.isMenu(null));
    }
}
