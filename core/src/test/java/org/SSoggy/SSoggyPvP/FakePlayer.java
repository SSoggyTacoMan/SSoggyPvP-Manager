package org.SSoggy.SSoggyPvP;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** A player that remembers everything it was shown. */
public final class FakePlayer implements PvPPlayer {

    public record ShownBar(String title, BarColor color, float progress) {}

    public final String name;
    public final Set<String> permissions = new HashSet<>(Set.of(PvPCore.USE_PERMISSION));
    public final Set<FakePlayer> hiddenPlayers = new HashSet<>();
    public final Map<Bar, ShownBar> bars = new EnumMap<>(Bar.class);
    public final List<String> chat = new ArrayList<>();
    public final List<String> titles = new ArrayList<>();
    public final List<String> sounds = new ArrayList<>();
    public String actionBar;
    public List<String> sidebar;
    public Menu menu;
    public String world = "world";
    public int[] position = {0, 64, 0};
    public float yaw;
    public boolean online = true;
    public boolean holdsWand;
    public boolean inventoryFull;
    public int particles;
    public Runnable onKill = () -> { };

    public FakePlayer(String name) {
        this.name = name;
    }

    public void moveTo(int x, int y, int z) {
        position = new int[]{x, y, z};
    }

    /** All chat so far, without colors, and forgets it. */
    public String readChat() {
        String all = Text.stripColor(String.join("\n", chat));
        chat.clear();
        return all;
    }

    @Override public UUID id() { return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)); }
    @Override public String name() { return name; }
    @Override public boolean isOnline() { return online; }
    @Override public boolean canSee(PvPPlayer other) { return !hiddenPlayers.contains(other); }
    @Override public boolean hasPermission(String permission) { return permissions.contains(permission); }
    @Override public String world() { return world; }
    @Override public int x() { return position[0]; }
    @Override public int y() { return position[1]; }
    @Override public int z() { return position[2]; }
    @Override public float yaw() { return yaw; }
    @Override public float pitch() { return 0; }
    @Override public void send(String text) { chat.add(text); }
    @Override public void actionBar(String text) { actionBar = Text.stripColor(text); }
    @Override public void sound(String sound) { sounds.add(sound); }
    @Override public void hideBar(Bar bar) { bars.remove(bar); }
    @Override public void showSidebar(String title, List<String> lines) { sidebar = lines.stream().map(Text::stripColor).toList(); }
    @Override public void hideSidebar() { sidebar = null; }
    @Override public void openMenu(Menu shown) { menu = shown; }
    @Override public boolean hasMenuOpen() { return menu != null; }
    @Override public void closeMenu() { menu = null; }
    @Override public boolean giveWand() { return holdsWand = !inventoryFull; }
    @Override public boolean holdsWand() { return holdsWand; }
    @Override public void particle(double x, double y, double z) { particles++; }
    @Override public void kill() { onKill.run(); }

    @Override
    public void title(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        titles.add(Text.stripColor(title + "|" + subtitle));
    }

    @Override
    public void showBar(Bar bar, String title, BarColor color, BarStyle style, float progress) {
        bars.put(bar, new ShownBar(Text.stripColor(title), color, progress));
    }
}
