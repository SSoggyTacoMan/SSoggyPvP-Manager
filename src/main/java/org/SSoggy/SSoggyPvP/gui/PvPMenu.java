package org.SSoggy.SSoggyPvP.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

public final class PvPMenu {

    public static final int SIZE = 27;
    public static final int SLOT_TOGGLE = 11;
    public static final int SLOT_INFO = 13;
    public static final int SLOT_ZONE = 15;
    public static final int SLOT_CLOSE = 22;

    private PvPMenu() {}

    public static boolean isMenu(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof PvPMenuHolder;
    }

    /** Opens a fresh menu for the player. */
    public static void open(PvPTogglePlugin plugin, Player player) {
        PvPMenuHolder holder = new PvPMenuHolder(player.getUniqueId());
        String title = ConfigUtil.getMessage(plugin.getConfig(), "gui.title", "&6&l⚔ SSoggyPvP");
        Inventory inv = Bukkit.createInventory(holder, SIZE, MessageUtil.colorize(title));
        holder.setInventory(inv);
        fill(plugin, player, inv);
        player.openInventory(inv);
    }

    /** Rebuilds the menu contents in place (used on open and by the refresh task). */
    public static void fill(PvPTogglePlugin plugin, Player player, Inventory inv) {
        inv.clear();

        PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());
        boolean effective = plugin.getPvPManager().isEffectivePvPEnabled(player);
        boolean forced = plugin.getPvPManager().isForcedPvP(player);
        PvPZone zone = plugin.getZoneManager().getZoneAt(player.getLocation());

        // toggle button
        boolean on = data.isPvpEnabled();
        ItemStack toggle = new ItemStack(on ? Material.LIME_DYE : Material.RED_DYE);
        ItemMeta toggleMeta = toggle.getItemMeta();
        if (toggleMeta != null) {
            toggleMeta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                    on ? "gui.toggle-on" : "gui.toggle-off", on ? "&a&lPvP: ON" : "&c&lPvP: OFF")));
            List<String> lore = new ArrayList<>();
            if (forced) {
                String reason = zone != null ? "zone" : "playtime debt";
                lore.add(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                        "gui.forced-lore", "&c&lFORCED: %reason%").replace("%reason%", reason)));
            } else {
                lore.add(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                        "gui.click-to-toggle", "&7Click to toggle PvP")));
            }
            toggleMeta.setLore(lore);
            toggle.setItemMeta(toggleMeta);
        }
        inv.setItem(SLOT_TOGGLE, toggle);

        // status info
        ItemStack info = new ItemStack(Material.PAPER);
        ItemMeta infoMeta = info.getItemMeta();
        if (infoMeta != null) {
            infoMeta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                    "gui.info-name", "&e&lYour Status")));
            List<String> lore = new ArrayList<>();
            lore.add("&7PvP: " + (effective ? "&a&lON" : "&c&lOFF"));
            lore.add("&7Manual toggle: " + (on ? "&aOn" : "&cOff"));
            if (forced) {
                lore.add("&7Forced: &c&lYes" + (zone != null ? " &7(zone)" : " &7(playtime debt)"));
                if (data.getPvpDebtSeconds() > 0) {
                    lore.add("&7Debt: &f" + MessageUtil.formatTime(data.getPvpDebtSeconds()));
                }
            } else {
                lore.add("&7Forced: &aNo");
                long cycle = plugin.getPlaytimeManager().getCycleSeconds();
                if (cycle > 0 && !player.hasPermission("pvptoggle.bypass")) {
                    long remaining = cycle - (data.getTotalPlaytimeSeconds() % cycle);
                    lore.add("&7Next forced PvP: &f" + MessageUtil.formatTime(remaining));
                }
            }
            if (plugin.getPvPManager().isInCombat(player)) {
                lore.add("&7In combat: &c" + MessageUtil.formatTime(
                        plugin.getPvPManager().getCombatRemainingSeconds(player)));
            }
            lore.add("&7Playtime: &f" + MessageUtil.formatTime(data.getTotalPlaytimeSeconds()));
            infoMeta.setLore(lore.stream().map(MessageUtil::colorize).toList());
            info.setItemMeta(infoMeta);
        }
        inv.setItem(SLOT_INFO, info);

        // zone indicator
        ItemStack zoneItem = new ItemStack(Material.COMPASS);
        ItemMeta zoneMeta = zoneItem.getItemMeta();
        if (zoneMeta != null) {
            if (zone != null) {
                zoneMeta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                        "gui.in-zone-name", "&e&lForced PvP Zone")));
                zoneMeta.setLore(List.of(MessageUtil.colorize("&7You are inside &f" + zone.getName())));
            } else {
                zoneMeta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                        "gui.not-in-zone-name", "&7Not in a forced zone")));
            }
            zoneItem.setItemMeta(zoneMeta);
        }
        inv.setItem(SLOT_ZONE, zoneItem);

        // close button
        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        if (closeMeta != null) {
            closeMeta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(plugin.getConfig(),
                    "gui.close-name", "&c&lClose")));
            close.setItemMeta(closeMeta);
        }
        inv.setItem(SLOT_CLOSE, close);
    }
}
