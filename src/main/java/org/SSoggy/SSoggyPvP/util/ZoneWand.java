package org.SSoggy.SSoggyPvP.util;

import java.util.List;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** The zone selection tool, recognised by a hidden tag so renamed or look-alike items never match. */
public final class ZoneWand {

    private ZoneWand() {}

    public static ItemStack create(Plugin plugin) {
        FileConfiguration config = plugin.getConfig();
        ItemStack wand = new ItemStack(ConfigUtil.getWandMaterial(config));
        ItemMeta meta = wand.getItemMeta();
        meta.setDisplayName(MessageUtil.colorize(ConfigUtil.getMessage(config, "zone-wand-name")));
        meta.setLore(List.of(
                MessageUtil.colorize("&7Left click: set position 1"),
                MessageUtil.colorize("&7Right click: set position 2")));
        meta.getPersistentDataContainer().set(key(plugin), PersistentDataType.BYTE, (byte) 1);
        wand.setItemMeta(meta);
        return wand;
    }

    public static boolean isWand(Plugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(key(plugin), PersistentDataType.BYTE);
    }

    private static NamespacedKey key(Plugin plugin) {
        return new NamespacedKey(plugin, "zone_wand");
    }
}
