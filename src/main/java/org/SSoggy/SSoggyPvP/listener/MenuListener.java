package org.SSoggy.SSoggyPvP.listener;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.gui.PvPMenu;
import org.SSoggy.SSoggyPvP.gui.PvPMenuHolder;
import org.SSoggy.SSoggyPvP.util.SoundUtil;

public class MenuListener implements Listener {

    private final PvPTogglePlugin plugin;
    private BukkitTask refreshTask;

    public MenuListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    /** Refreshes open menus every 10 ticks so countdowns stay live. */
    public void startRefreshTask() {
        refreshTask = new BukkitRunnable() {
            @Override
            public void run() {
                refreshOpenMenus();
            }
        }.runTaskTimer(plugin, 10L, 10L);
    }

    public void stopRefreshTask() {
        if (refreshTask != null) refreshTask.cancel();
        refreshTask = null;
    }

    void refreshOpenMenus() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory top = player.getOpenInventory() != null ? player.getOpenInventory().getTopInventory() : null;
            if (PvPMenu.isMenu(top)) {
                PvPMenu.fill(plugin, player, top);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!PvPMenu.isMenu(event.getView().getTopInventory())) return;
        // block everything inside the menu (clicks, shift-clicks, number keys)
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        // ignore clicks in the player's own inventory while the menu is open
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getRawSlot();
        if (slot == PvPMenu.SLOT_TOGGLE) {
            if (!player.hasPermission("pvptoggle.use")) {
                player.closeInventory();
                return;
            }
            SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
            plugin.getPvPCommand().toggle(player);
            PvPMenu.fill(plugin, player, event.getView().getTopInventory());
        } else if (slot == PvPMenu.SLOT_CLOSE) {
            SoundUtil.playConfigured(player, plugin.getConfig(), "gui-click");
            player.closeInventory();
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (PvPMenu.isMenu(event.getView().getTopInventory())) {
            event.setCancelled(true);
        }
    }
}
