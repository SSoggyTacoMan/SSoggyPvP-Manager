package org.SSoggy.SSoggyPvP.bukkit;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;

import org.SSoggy.SSoggyPvP.PvPCore;

/**
 * Forwards player events. It deliberately never touches InventoryView, which changed from a class to an
 * interface in 1.21 and would break binary compatibility across the supported versions.
 */
final class PlayerListener implements Listener {

    private final BukkitPlatform platform;
    private final PvPCore core;

    PlayerListener(BukkitPlatform platform, PvPCore core) {
        this.platform = platform;
        this.core = core;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        core.onJoin(platform.add(event.getPlayer()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (!platform.isRealPlayer(event.getPlayer())) return;
        core.onQuit(platform.player(event.getPlayer()));
        platform.remove(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (!platform.isRealPlayer(victim)) return;
        Player killer = victim.getKiller();
        core.onDeath(platform.player(victim),
                killer == null || !platform.isKnownPlayer(killer) ? null : platform.player(killer));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        core.onRespawn(platform.player(event.getPlayer()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (core.combat().blocksCommand(platform.player(event.getPlayer()), event.getMessage())) event.setCancelled(true);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getHand() != EquipmentSlot.HAND) return;
        boolean left = event.getAction() == Action.LEFT_CLICK_BLOCK;
        if (!left && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (core.zoneTracker().onWandClick(platform.player(event.getPlayer()), left,
                block.getX(), block.getY(), block.getZ())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (BukkitPlayer.isMenu(event.getInventory()) && event.getPlayer() instanceof Player player) {
            platform.player(player).menuOpened(event.getInventory());
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (BukkitPlayer.isMenu(event.getInventory()) && event.getPlayer() instanceof Player player) {
            platform.player(player).menuClosed(event.getInventory());
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!BukkitPlayer.isMenu(event.getInventory())) return;
        // also blocks shift-clicks and number keys from the player's own inventory
        event.setCancelled(true);
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) return;
        // raw slots below the menu size belong to the menu, higher ones to the player
        if (event.getWhoClicked() instanceof Player player) {
            core.status().click(platform.player(player), event.getRawSlot());
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (BukkitPlayer.isMenu(event.getInventory())) event.setCancelled(true);
    }
}
