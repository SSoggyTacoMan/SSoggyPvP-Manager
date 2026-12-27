package org.SSoggy.SSoggyPvP.listener;

import java.io.File;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.command.PvPCommand;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MenuListenerTest {

    @TempDir
    File folder;
    private TestServer server;
    private MenuListener listener;
    private Player player;
    private Inventory menu;
    private final ItemMeta meta = mock(ItemMeta.class);

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        ItemFactory items = mock(ItemFactory.class);
        when(items.getItemMeta(any(Material.class))).thenReturn(meta);
        server.bukkit.when(Bukkit::getItemFactory).thenReturn(items);
        menu = mock(Inventory.class);
        server.bukkit.when(() -> Bukkit.createInventory(any(), anyInt(), anyString())).thenAnswer(call -> {
            when(menu.getHolder()).thenReturn(call.getArgument(0, InventoryHolder.class));
            return menu;
        });
        PvPCommand command = new PvPCommand(server.plugin);
        when(server.plugin.getPvPCommand()).thenReturn(command);
        listener = new MenuListener(server.plugin);
        player = server.join("Steve");
        PvPMenu.open(server.plugin, player);
        InventoryOpenEvent open = mock(InventoryOpenEvent.class);
        when(open.getInventory()).thenReturn(menu);
        when(open.getPlayer()).thenReturn(player);
        listener.onInventoryOpen(open);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private InventoryClickEvent click(Inventory inventory, int rawSlot) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getInventory()).thenReturn(inventory);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getRawSlot()).thenReturn(rawSlot);
        listener.onInventoryClick(event);
        return event;
    }

    @Test
    void menuShowsTheCurrentState() {
        verify(player).openInventory(menu);
        verify(menu).setItem(eq(PvPMenu.SLOT_TOGGLE), argThat((ItemStack item) -> item.getType() == Material.RED_DYE));
        verify(meta).setDisplayName("§7Not in a forced PvP zone");

        server.createZone("arena", server.world);
        TestServer.place(player, server.world, 105, 64, 105);
        listener.refreshOpenMenus();
        verify(meta).setLore(java.util.List.of("§cForced on by a PvP zone"));
        verify(meta).setLore(java.util.List.of("§7You are inside §farena"));
    }

    @Test
    void toggleButtonToggles() {
        verify(click(menu, PvPMenu.SLOT_TOGGLE)).setCancelled(true);
        assertTrue(server.data(player).isPvpEnabled());
        verify(menu).setItem(eq(PvPMenu.SLOT_TOGGLE), argThat((ItemStack item) -> item.getType() == Material.LIME_DYE));
    }

    @Test
    void closeButtonClosesOnTheNextTick() {
        click(menu, PvPMenu.SLOT_CLOSE);
        verify(player, never()).closeInventory();
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(server.scheduler).runTask(eq(server.plugin), task.capture());
        task.getValue().run();
        verify(player).closeInventory();
    }

    @Test
    void closeButtonDoesNotCloseAnInventoryOpenedInTheMeantime() {
        click(menu, PvPMenu.SLOT_CLOSE);
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(server.scheduler).runTask(eq(server.plugin), task.capture());
        closeMenu();
        task.getValue().run();
        verify(player, never()).closeInventory();
    }

    private void closeMenu() {
        InventoryCloseEvent close = mock(InventoryCloseEvent.class);
        when(close.getInventory()).thenReturn(menu);
        when(close.getPlayer()).thenReturn(player);
        listener.onInventoryClose(close);
    }

    @Test
    void itemsCannotBeMoved() {
        verify(click(menu, PvPMenu.SIZE + PvPMenu.SLOT_TOGGLE)).setCancelled(true);
        assertFalse(server.data(player).isPvpEnabled());

        InventoryDragEvent drag = mock(InventoryDragEvent.class);
        when(drag.getInventory()).thenReturn(menu);
        listener.onInventoryDrag(drag);
        verify(drag).setCancelled(true);
    }

    @Test
    void otherInventoriesAreLeftAlone() {
        verify(click(mock(Inventory.class), PvPMenu.SLOT_TOGGLE), never()).setCancelled(anyBoolean());
    }

    @Test
    void closedMenusAreNoLongerRefreshed() {
        closeMenu();
        clearInvocations(menu);
        listener.refreshOpenMenus();
        verify(menu, never()).setItem(anyInt(), any());
    }

    @Test
    void disablingThePluginClosesOpenMenus() {
        listener.stop();
        verify(player).closeInventory();
    }
}
