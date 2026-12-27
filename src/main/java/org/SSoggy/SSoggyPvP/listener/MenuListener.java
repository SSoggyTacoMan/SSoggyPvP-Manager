package org.SSoggy.SSoggyPvP.listener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;
import org.SSoggy.SSoggyPvP.util.SoundUtil;

/**
 * Handles the PvP menu. It deliberately never touches InventoryView, which changed from a class to an
 * interface in 1.21 and would break binary compatibility across the supported versions.
 */
public class MenuListener implements Listener {

    private final PvPTogglePlugin plugin;
    private final Map<Player, Inventory> openMenus = new HashMap<>();
    private BukkitTask refreshTask;

    public MenuListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshOpenMenus, 10L, 10L);
    }

    /** Also closes open menus: once this listener is gone, their items could be taken out. */
    public void stop() {
        if (refreshTask != null) refreshTask.cancel();
        refreshTask = null;
        List.copyOf(openMenus.keySet()).forEach(Player::closeInventory);
        openMenus.clear();
    }

    void refreshOpenMenus() {
        openMenus.forEach((player, menu) -> PvPMenu.fill(plugin, player, menu));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (PvPMenu.isMenu(event.getInventory()) && event.getPlayer() instanceof Player player) {
            openMenus.put(player, event.getInventory());
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (PvPMenu.isMenu(event.getInventory()) && event.getPlayer() instanceof Player player) {
            openMenus.remove(player, event.getInventory());
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!PvPMenu.isMenu(event.getInventory())) return;
        // also blocks shift-clicks and number keys from the player's own inventory
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // raw slots below the menu size belong to the menu, higher ones to the player
        switch (event.getRawSlot()) {
            case PvPMenu.SLOT_TOGGLE -> {
                SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
                plugin.getPvPCommand().toggle(player);
                PvPMenu.fill(plugin, player, event.getInventory());
            }
            case PvPMenu.SLOT_CLOSE -> {
                SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
                // an inventory must not be closed from inside its own click event
                Inventory menu = event.getInventory();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    // opening something else in the meantime already closed the menu
                    if (openMenus.get(player) == menu) player.closeInventory();
                });
            }
            default -> { }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (PvPMenu.isMenu(event.getInventory())) event.setCancelled(true);
    }
}
