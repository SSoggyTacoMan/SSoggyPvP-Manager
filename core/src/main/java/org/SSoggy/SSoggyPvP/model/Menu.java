package org.SSoggy.SSoggyPvP.model;

import java.util.List;
import java.util.Map;

/** Contents of the {@code /pvp menu} chest. */
public record Menu(String title, Map<Integer, Item> items) {

    public static final int ROWS = 3;
    public static final int SIZE = ROWS * 9;

    /** What an item looks like; {@link #item} is both the vanilla id and, in capitals, the Bukkit name. */
    public enum Icon {
        ON("lime_dye"), OFF("red_dye"), STATUS("paper"), ZONE("compass"), STATS("iron_sword"),
        SIDEBAR("oak_sign"), CLOSE("barrier");

        public final String item;

        Icon(String item) {
            this.item = item;
        }
    }

    public record Item(Icon icon, String name, List<String> lore) {}
}
