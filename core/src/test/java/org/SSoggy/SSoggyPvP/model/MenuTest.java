package org.SSoggy.SSoggyPvP.model;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MenuTest {

    @Test
    void chestDimensionsAreThreeRowsOfNineSlots() {
        assertEquals(3, Menu.ROWS);
        assertEquals(27, Menu.SIZE);
    }

    @Test
    void iconsExposeTheirVanillaItemIds() {
        assertEquals("lime_dye", Menu.Icon.ON.item);
        assertEquals("red_dye", Menu.Icon.OFF.item);
        assertEquals("paper", Menu.Icon.STATUS.item);
        assertEquals("compass", Menu.Icon.ZONE.item);
        assertEquals("iron_sword", Menu.Icon.STATS.item);
        assertEquals("oak_sign", Menu.Icon.SIDEBAR.item);
        assertEquals("barrier", Menu.Icon.CLOSE.item);
    }

    @Test
    void menuAndItemRecordsRetainTheirContents() {
        Menu.Item item = new Menu.Item(Menu.Icon.ZONE, "Zone", List.of("Safe", "PvP"));
        Menu menu = new Menu("PvP menu", Map.of(4, item));

        assertEquals("PvP menu", menu.title());
        assertEquals(item, menu.items().get(4));
        assertEquals(Menu.Icon.ZONE, item.icon());
        assertEquals("Zone", item.name());
        assertEquals(List.of("Safe", "PvP"), item.lore());
    }
}
