package org.SSoggy.SSoggyPvP.gui;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.StatusLines;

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

    public static void open(PvPTogglePlugin plugin, Player player) {
        PvPMenuHolder holder = new PvPMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, SIZE, text(plugin.getConfig(), "gui.title"));
        holder.setInventory(inventory);
        fill(plugin, player, inventory);
        player.openInventory(inventory);
    }

    /** Writes the menu contents in place, both when opening and on every refresh. */
    public static void fill(PvPTogglePlugin plugin, Player player, Inventory inventory) {
        FileConfiguration config = plugin.getConfig();
        boolean on = plugin.getPvPManager().getPlayerData(player.getUniqueId()).isPvpEnabled();
        String hint = plugin.getPvPManager().isForcedPvP(player)
                ? text(config, "gui.forced-lore", "%reason%", StatusLines.reason(plugin, player))
                : text(config, "gui.click-to-toggle");
        PvPZone zone = plugin.getZoneManager().getZoneAt(player.getLocation());

        inventory.setItem(SLOT_TOGGLE, item(on ? Material.LIME_DYE : Material.RED_DYE,
                text(config, on ? "gui.toggle-on" : "gui.toggle-off"), List.of(hint)));
        inventory.setItem(SLOT_INFO, item(Material.PAPER,
                text(config, "gui.info-name"), StatusLines.build(plugin, player)));
        inventory.setItem(SLOT_ZONE, zone == null
                ? item(Material.COMPASS, text(config, "gui.not-in-zone-name"), List.of())
                : item(Material.COMPASS, text(config, "gui.in-zone-name"),
                        List.of(text(config, "gui.in-zone-lore", "%zone%", zone.getName()))));
        inventory.setItem(SLOT_CLOSE, item(Material.BARRIER, text(config, "gui.close-name"), List.of()));
    }

    private static String text(FileConfiguration config, String key, String... placeholders) {
        return MessageUtil.colorize(ConfigUtil.getMessage(config, key, placeholders));
    }

    private static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
