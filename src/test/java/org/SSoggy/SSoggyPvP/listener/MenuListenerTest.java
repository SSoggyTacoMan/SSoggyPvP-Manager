package org.SSoggy.SSoggyPvP.listener;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.command.PvPCommand;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;
import org.SSoggy.SSoggyPvP.gui.PvPMenuHolder;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MenuListenerTest {

    private PvPTogglePlugin plugin;
    private PvPCommand pvpCommand;
    private MenuListener listener;
    private Player player;
    private Inventory top;
    private InventoryView view;
    private InventoryClickEvent clickEvent;
    private MockedStatic<Bukkit> mockedBukkit;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        pvpCommand = mock(PvPCommand.class);
        FileConfiguration config = mock(FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getPvPCommand()).thenReturn(pvpCommand);

        // PvPMenu.fill() needs these when the toggle slot refreshes the menu
        PvPManager pvpManager = mock(PvPManager.class);
        ZoneManager zoneManager = mock(ZoneManager.class);
        PlaytimeManager playtimeManager = mock(PlaytimeManager.class);
        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getPlaytimeManager()).thenReturn(playtimeManager);
        PlayerData data = new PlayerData();
        when(pvpManager.getPlayerData(any())).thenReturn(data);
        when(pvpManager.isEffectivePvPEnabled(any())).thenReturn(false);
        when(pvpManager.isForcedPvP(any())).thenReturn(false);
        when(zoneManager.getZoneAt(any())).thenReturn(null);
        when(playtimeManager.getCycleSeconds()).thenReturn(3600L);

        mockedBukkit = mockStatic(Bukkit.class);
        ItemFactory factory = mock(ItemFactory.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(factory.getItemMeta(any(Material.class))).thenReturn(meta);
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(factory);
        mockedBukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.List.of());

        listener = new MenuListener(plugin);

        player = mock(Player.class);
        UUID playerId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getLocation()).thenReturn(mock(Location.class));
        when(player.hasPermission("pvptoggle.bypass")).thenReturn(false);
        when(player.hasPermission("pvptoggle.use")).thenReturn(true);

        top = mock(Inventory.class);
        PvPMenuHolder holder = new PvPMenuHolder(playerId);
        when(top.getHolder()).thenReturn(holder);

        view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);

        clickEvent = mock(InventoryClickEvent.class);
        when(clickEvent.getView()).thenReturn(view);
        when(clickEvent.getWhoClicked()).thenReturn(player);
        when(clickEvent.getClickedInventory()).thenReturn(top);
    }

    @AfterEach
    void tearDown() {
        mockedBukkit.close();
    }

    @Test
    void testToggleSlotCancelsAndToggles() {
        when(clickEvent.getRawSlot()).thenReturn(PvPMenu.SLOT_TOGGLE);

        listener.onInventoryClick(clickEvent);

        verify(clickEvent).setCancelled(true);
        verify(pvpCommand).toggle(player);
    }

    @Test
    void testToggleSlotWithoutUsePermissionClosesWithoutToggling() {
        when(player.hasPermission("pvptoggle.use")).thenReturn(false);
        when(clickEvent.getRawSlot()).thenReturn(PvPMenu.SLOT_TOGGLE);

        listener.onInventoryClick(clickEvent);

        verify(clickEvent).setCancelled(true);
        verify(player).closeInventory();
        verify(pvpCommand, never()).toggle(any());
    }

    @Test
    void testCloseSlotClosesInventory() {
        when(clickEvent.getRawSlot()).thenReturn(PvPMenu.SLOT_CLOSE);

        listener.onInventoryClick(clickEvent);

        verify(clickEvent).setCancelled(true);
        verify(player).closeInventory();
        verify(pvpCommand, never()).toggle(any());
    }

    @Test
    void testBottomInventoryClickCancelledButNoAction() {
        Inventory bottom = mock(Inventory.class);
        when(clickEvent.getClickedInventory()).thenReturn(bottom);
        when(clickEvent.getRawSlot()).thenReturn(PvPMenu.SLOT_TOGGLE);

        listener.onInventoryClick(clickEvent);

        verify(clickEvent).setCancelled(true);
        verify(pvpCommand, never()).toggle(any());
    }

    @Test
    void testNonMenuInventoryNotCancelled() {
        Inventory other = mock(Inventory.class);
        when(other.getHolder()).thenReturn(null);
        InventoryView otherView = mock(InventoryView.class);
        when(otherView.getTopInventory()).thenReturn(other);
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getView()).thenReturn(otherView);

        listener.onInventoryClick(event);

        verify(event, never()).setCancelled(true);
    }

    @Test
    void testDragInMenuCancelled() {
        InventoryDragEvent drag = mock(InventoryDragEvent.class);
        when(drag.getView()).thenReturn(view);

        listener.onInventoryDrag(drag);

        verify(drag).setCancelled(true);
    }
}
