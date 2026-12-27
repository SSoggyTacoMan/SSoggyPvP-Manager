package org.SSoggy.SSoggyPvP.platform;

import java.util.List;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.Menu;

/**
 * An online player. Two objects with the same id are the same player. All texts passed in already use
 * § color codes. Main thread only.
 */
public interface PvPPlayer extends CommandSource {

    /** The boss bars a player can have, one of each. */
    enum Bar { DEBT, ZONE, EVENT }

    UUID id();

    boolean isOnline();

    boolean canSee(PvPPlayer other);

    String world();

    int x();

    int y();

    int z();

    float yaw();

    float pitch();

    void actionBar(String text);

    void title(String title, String subtitle, int fadeIn, int stay, int fadeOut);

    /** Plays a Bukkit sound name or a sound key. Unknown names stay silent. */
    void sound(String name);

    void showBar(Bar bar, String title, BarColor color, BarStyle style, float progress);

    void hideBar(Bar bar);

    void showSidebar(String title, List<String> lines);

    void hideSidebar();

    /** Opens the menu, or updates it in place when the player already has it open. */
    void openMenu(Menu menu);

    boolean hasMenuOpen();

    void closeMenu();

    /** Returns false when the inventory is full. */
    boolean giveWand();

    boolean holdsWand();

    void particle(double x, double y, double z);

    void kill();
}
