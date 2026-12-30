package org.SSoggy.SSoggyPvP.bukkit;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

final class BukkitPlayer implements PvPPlayer {

    private static final String OBJECTIVE = "ssoggypvp";

    /** Marks an inventory as the PvP menu so clicks can be intercepted. */
    static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final BukkitPlatform platform;
    private final Player player;
    private final Map<Bar, BossBar> bars = new EnumMap<>(Bar.class);
    private Scoreboard sidebar;
    private Inventory openMenu;

    BukkitPlayer(BukkitPlatform platform, Player player) {
        this.platform = platform;
        this.player = player;
    }

    @Override
    public UUID id() {
        return player.getUniqueId();
    }

    @Override
    public String name() {
        return player.getName();
    }

    @Override
    public boolean isOnline() {
        return player.isOnline();
    }

    @Override
    public boolean canSee(PvPPlayer other) {
        return player.canSee(((BukkitPlayer) other).player);
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public String world() {
        return player.getWorld().getName();
    }

    @Override
    public int x() {
        return player.getLocation().getBlockX();
    }

    @Override
    public int y() {
        return player.getLocation().getBlockY();
    }

    @Override
    public int z() {
        return player.getLocation().getBlockZ();
    }

    @Override
    public float yaw() {
        return player.getLocation().getYaw();
    }

    @Override
    public float pitch() {
        return player.getLocation().getPitch();
    }

    @Override
    public void send(String text) {
        player.sendMessage(text);
    }

    @Override
    public void actionBar(String text) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(text));
    }

    @Override
    public void title(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
    }

    @Override
    public void sound(String name) {
        if (BukkitPlatform.isSoundKey(name)) {
            player.playSound(player.getLocation(), name.toLowerCase(Locale.ROOT), 1, 1);
            return;
        }
        Sound sound = BukkitPlatform.parseSound(name);
        if (sound != null) player.playSound(player.getLocation(), sound, 1, 1);
    }

    @Override
    public void showBar(Bar bar, String title, BarColor color, BarStyle style, float progress) {
        BossBar shown = bars.computeIfAbsent(bar, key -> {
            BossBar created = Bukkit.createBossBar(title, convert(color), convert(style));
            created.addPlayer(player);
            return created;
        });
        shown.setTitle(title);
        shown.setColor(convert(color));
        shown.setStyle(convert(style));
        float clamped = Float.isNaN(progress) ? 0f : Math.max(0f, Math.min(1f, progress));
        shown.setProgress(clamped);
    }

    private static org.bukkit.boss.BarColor convert(BarColor color) {
        return org.bukkit.boss.BarColor.valueOf(color.name());
    }

    private static org.bukkit.boss.BarStyle convert(BarStyle style) {
        return org.bukkit.boss.BarStyle.valueOf(style.name());
    }

    @Override
    public void hideBar(Bar bar) {
        BossBar shown = bars.remove(bar);
        if (shown != null) shown.removeAll();
    }

    /** Steps aside when another plugin gives the player its own scoreboard. */
    @Override
    public void showSidebar(String title, List<String> lines) {
        if (sidebar == null || !sidebar.equals(player.getScoreboard())) {
            sidebar = null;
            if (!player.getScoreboard().equals(Bukkit.getScoreboardManager().getMainScoreboard())) return;
            sidebar = Bukkit.getScoreboardManager().getNewScoreboard();
            sidebar.registerNewObjective(OBJECTIVE, Criteria.DUMMY, title).setDisplaySlot(DisplaySlot.SIDEBAR);
            player.setScoreboard(sidebar);
        }
        Objective objective = sidebar.getObjective(OBJECTIVE);
        if (!title.equals(objective.getDisplayName())) objective.setDisplayName(title);
        // give every row a unique invisible suffix so duplicate lines never collapse into one
        Set<String> shown = new HashSet<>();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = lines.get(i) + rowTag(i);
            shown.add(entry);
            objective.getScore(entry).setScore(score--);
        }
        for (String entry : sidebar.getEntries()) {
            if (!shown.contains(entry)) sidebar.resetScores(entry);
        }
    }

    private static String rowTag(int index) {
        return "§" + Integer.toHexString(index & 15) + "§r";
    }

    @Override
    public void hideSidebar() {
        if (sidebar != null && sidebar.equals(player.getScoreboard())) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
        sidebar = null;
    }

    static boolean isMenu(Inventory inventory) {
        return inventory.getHolder() instanceof MenuHolder;
    }

    void menuOpened(Inventory menu) {
        openMenu = menu;
    }

    void menuClosed(Inventory menu) {
        if (openMenu == menu) openMenu = null;
    }

    @Override
    public void openMenu(Menu menu) {
        if (openMenu != null) {
            fill(openMenu, menu);
            return;
        }
        MenuHolder holder = new MenuHolder();
        holder.inventory = Bukkit.createInventory(holder, Menu.SIZE, menu.title());
        fill(holder.inventory, menu);
        player.openInventory(holder.inventory);
    }

    private static void fill(Inventory inventory, Menu menu) {
        for (int slot = 0; slot < Menu.SIZE; slot++) {
            Menu.Item item = menu.items().get(slot);
            if (item == null) {
                inventory.setItem(slot, null);
                continue;
            }
            ItemStack stack = new ItemStack(Material.valueOf(item.icon().item.toUpperCase(Locale.ROOT)));
            ItemMeta meta = stack.getItemMeta();
            meta.setDisplayName(item.name());
            meta.setLore(item.lore());
            stack.setItemMeta(meta);
            inventory.setItem(slot, stack);
        }
    }

    @Override
    public boolean hasMenuOpen() {
        return openMenu != null;
    }

    @Override
    public void closeMenu() {
        player.closeInventory();
    }

    @Override
    public boolean giveWand() {
        return player.getInventory().addItem(platform.createWand()).isEmpty();
    }

    @Override
    public boolean holdsWand() {
        return platform.isWand(player.getInventory().getItemInMainHand());
    }

    @Override
    public void particle(double x, double y, double z) {
        player.spawnParticle(platform.previewParticle(), x, y, z, 1, 0, 0, 0, 0);
    }

    @Override
    public void kill() {
        player.setHealth(0);
    }
}
