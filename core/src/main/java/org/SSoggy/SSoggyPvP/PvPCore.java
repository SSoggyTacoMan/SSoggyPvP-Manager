package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.command.PvPAdminCommand;
import org.SSoggy.SSoggyPvP.command.PvPCommand;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.manager.CombatManager;
import org.SSoggy.SSoggyPvP.manager.EventManager;
import org.SSoggy.SSoggyPvP.manager.PlayerStore;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPRules;
import org.SSoggy.SSoggyPvP.manager.StatsManager;
import org.SSoggy.SSoggyPvP.manager.StatusView;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.manager.ZoneTracker;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.platform.Platform;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.AdminLog;
import org.SSoggy.SSoggyPvP.util.Text;
import org.SSoggy.SSoggyPvP.util.UpdateChecker;

/**
 * Everything the plugin does, independent of the server software. A platform creates one of these,
 * forwards server events to the {@code on...} methods and calls {@link #tick} twenty times a second.
 * Everything here runs on the main thread, except for saving.
 */
public final class PvPCore {

    public static final String USE_PERMISSION = "pvptoggle.use";
    public static final String ADMIN_PERMISSION = "pvptoggle.admin";
    public static final String BYPASS_PERMISSION = "pvptoggle.bypass";
    private static final int SAVE_DELAY_TICKS = 60;
    private static final int JOIN_MESSAGE_TICKS = 40;

    private record Delayed(long tick, Runnable task) {}

    private final Platform platform;
    private final List<Delayed> delayed = new ArrayList<>();
    private Config config;
    private long ticks;
    private long nextAutosave;
    private boolean savePending;
    private boolean stopping;

    private final PlayerStore players;
    private final ZoneManager zones;
    private final EventManager event;
    private final CombatManager combat;
    private final PlaytimeManager playtime;
    private final StatsManager stats;
    private final PvPRules rules;
    private final StatusView status;
    private final ZoneTracker zoneTracker;
    private final PvPCommand pvpCommand;
    private final PvPAdminCommand adminCommand;
    private final AdminLog adminLog;
    private final UpdateChecker updateChecker;

    public PvPCore(Platform platform) {
        this.platform = platform;
        Config loaded = Config.load(new File(platform.configFolder(), "config.yml"), platform.logger());
        if (loaded == null) {
            platform.logger().severe("Using the default settings until config.yml is fixed.");
            loaded = Config.defaults(platform.logger());
        }
        config = loaded;
        players = new PlayerStore(this);
        zones = new ZoneManager(this);
        event = new EventManager(this);
        combat = new CombatManager(this);
        playtime = new PlaytimeManager(this);
        stats = new StatsManager(this);
        rules = new PvPRules(this);
        status = new StatusView(this);
        zoneTracker = new ZoneTracker(this);
        adminLog = new AdminLog(file("admin.log"), platform.logger());
        pvpCommand = new PvPCommand(this);
        adminCommand = new PvPAdminCommand(this);
        updateChecker = new UpdateChecker(platform);
    }

    /** Loads the saved data. Call once, before players join. */
    public void start() {
        players.load();
        zones.load();
        scheduleAutosave();
        platform.configChanged();
        if (config.getBoolean("check-for-updates")) updateChecker.start();
    }

    /** Saves everything and removes what players see. The server is about to exit, so nothing is async. */
    public void stop() {
        stopping = true;
        updateChecker.stop();
        for (PvPPlayer player : platform.onlinePlayers()) {
            if (player.hasMenuOpen()) player.closeMenu();
            player.hideSidebar();
            for (PvPPlayer.Bar bar : PvPPlayer.Bar.values()) player.hideBar(bar);
        }
        players.save();
        zones.save();
    }

    /** Re-reads config.yml and zones.yml. Returns false, changing nothing, when config.yml is broken. */
    public boolean reload() {
        Config loaded = Config.load(new File(platform.configFolder(), "config.yml"), platform.logger());
        if (loaded == null) return false;
        useConfig(loaded);
        zones.load();
        platform.configChanged();
        return true;
    }

    /** Applies new settings to everything that is running. */
    void useConfig(Config newConfig) {
        config = newConfig;
        combat.loadConfig();
        playtime.loadConfig();
        stats.loadConfig();
        rules.loadConfig();
        zoneTracker.loadConfig();
        if (!config.getBoolean("gui.enabled")) {
            for (PvPPlayer player : platform.onlinePlayers()) {
                if (player.hasMenuOpen()) player.closeMenu();
            }
        }
        if (config.getBoolean("check-for-updates")) updateChecker.start();
        scheduleAutosave();
    }

    private void scheduleAutosave() {
        nextAutosave = ticks + config.getBetween("save-interval", 1, 10_080, 5) * 60 * 20;
    }

    public void tick() {
        ticks++;
        runDelayed();
        if (ticks % 5 == 0) zoneTracker.tick();
        if (ticks % 10 == 0) {
            zoneTracker.drawSelections();
            if (config.getBoolean("gui.enabled")) {
                for (PvPPlayer player : platform.onlinePlayers()) {
                    if (player.hasMenuOpen()) player.openMenu(status.menu(player));
                }
            }
        }
        if (ticks % 20 == 0) {
            event.tick();
            combat.tick();
            rules.tick();
            playtime.tick();
            stats.tick();
            platform.onlinePlayers().forEach(this::updateSidebar);
        }
        if (ticks >= nextAutosave) {
            scheduleAutosave();
            saveAllAsync();
        }
    }

    private void runDelayed() {
        if (delayed.isEmpty()) return;
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Delayed> it = delayed.iterator(); it.hasNext(); ) {
            Delayed next = it.next();
            if (next.tick() > ticks) continue;
            due.add(next.task());
            it.remove();
        }
        due.forEach(Runnable::run);
    }

    public void later(int delayTicks, Runnable task) {
        delayed.add(new Delayed(ticks + delayTicks, task));
    }

    private void saveAllAsync() {
        players.saveAsync();
        platform.runAsync(zones::save);
    }

    /** Saves player data soon, off the main thread. Requests made in the meantime share one write. */
    public void requestSave() {
        if (savePending) return;
        savePending = true;
        later(SAVE_DELAY_TICKS, () -> {
            savePending = false;
            players.saveAsync();
        });
    }

    public void onJoin(PvPPlayer player) {
        players.get(player).setName(player.name());
        event.onJoin(player);
        later(JOIN_MESSAGE_TICKS, () -> {
            if (!player.isOnline()) return;
            long debt = players.get(player).getPvpDebtSeconds();
            if (debt > 0 && playtime.appliesTo(player)) message(player, "debt-join-reminder", "%time%", Text.time(debt));
            if (config.getBoolean("check-for-updates") && updateChecker.latest() != null
                    && player.hasPermission(ADMIN_PERMISSION)) {
                message(player, "update-available", "%latest%", updateChecker.latest(), "%current%", platform.version());
            }
        });
    }

    /** Call while the player is still in the world, so that combat logging can kill them. */
    public void onQuit(PvPPlayer player) {
        if (!stopping) combat.onQuit(player);
        rules.forget(player.id());
        playtime.forget(player.id());
        zoneTracker.forget(player.id());
        zones.clearSelection(player.id());
        requestSave();
    }

    /** {@code killer} is the player who gets the credit, or null. */
    public void onDeath(PvPPlayer victim, PvPPlayer killer) {
        PvPState state = rules.stateOutsideCombat(victim);
        CombatManager.Killer by = killer != null && !killer.id().equals(victim.id())
                ? new CombatManager.Killer(killer.id(), killer.name())
                : combat.takeLoggedOutKiller(victim);
        combat.clear(victim.id());
        if (by != null) {
            if (config.getBoolean("kill-feed.enabled")) {
                broadcast("kill-feed", "%killer%", by.name(), "%victim%", victim.name(), "%world%", victim.world(),
                        "%x%", String.valueOf(victim.x()), "%y%", String.valueOf(victim.y()), "%z%", String.valueOf(victim.z()));
            }
            stats.onKill(by.id(), by.name(), victim);
            rules.protectAfterRespawn(victim.id());
        }
        // covers falls, lava and other deaths without a killer too
        if (config.getBoolean("kill-feed.forced-deaths") && state.isForced() && state.on()) {
            broadcast("forced-death", "%victim%", victim.name(), "%reason%", status.reason(state));
        }
    }

    public void onRespawn(PvPPlayer player) {
        rules.onRespawn(player);
    }

    /** Shows, refreshes or hides the sidebar to match the config and the player's own setting. */
    public void updateSidebar(PvPPlayer player) {
        if (config.getBoolean("scoreboard.enabled") && players.get(player).isScoreboardEnabled()) {
            player.showSidebar(config.text("scoreboard.title"), status.lines(player));
        } else {
            player.hideSidebar();
        }
    }

    /** Sends the text at {@code messages.<key>}. An empty text sends nothing. */
    public void message(CommandSource receiver, String key, String... placeholders) {
        String text = config.text("messages." + key, placeholders);
        if (!text.isEmpty()) receiver.send(text);
    }

    public void actionBar(PvPPlayer player, String key, String... placeholders) {
        String text = config.text("messages." + key, placeholders);
        if (!text.isEmpty()) player.actionBar(text);
    }

    public void broadcast(String key, String... placeholders) {
        String text = config.text("messages." + key, placeholders);
        if (!text.isEmpty()) platform.broadcast(text);
    }

    public void title(PvPPlayer player, String key, String... placeholders) {
        if (!config.getBoolean("titles.enabled")) return;
        String title = config.text("titles." + key + ".title", placeholders);
        String subtitle = config.text("titles." + key + ".subtitle", placeholders);
        if (title.isEmpty() && subtitle.isEmpty()) return;
        player.title(title, subtitle, ticksSetting("fade-in"), ticksSetting("stay"), ticksSetting("fade-out"));
    }

    private int ticksSetting(String key) {
        return (int) Math.max(0, Math.min(72000, config.getLong("titles." + key)));
    }

    public void sound(PvPPlayer player, String key) {
        if (!config.getBoolean("sounds.enabled")) return;
        String name = config.getString("sounds." + key).trim();
        if (!name.isEmpty()) player.sound(name);
    }

    /** Values for placeholder plugins, or null when {@code key} is unknown. */
    public String placeholder(PvPPlayer player, String key) {
        PlayerData data = players.get(player);
        PvPState state = rules.stateOf(player);
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "pvp" -> config.text(state.on() ? "status.on" : "status.off");
            case "forced" -> String.valueOf(state.isForced());
            case "reason" -> status.reason(state);
            case "zone" -> zones.at(player) == null ? "" : zones.at(player).name();
            case "debt" -> Text.time(playtime.appliesTo(player) ? data.getPvpDebtSeconds() : 0);
            case "next_forced" -> {
                long next = playtime.secondsUntilForcedPvP(player);
                yield next < 0 ? "" : Text.time(next);
            }
            case "combat" -> Text.time(combat.secondsLeft(player));
            case "kills" -> String.valueOf(data.getKills());
            case "deaths" -> String.valueOf(data.getDeaths());
            case "streak" -> String.valueOf(data.getStreak());
            case "best_streak" -> String.valueOf(data.getBestStreak());
            case "playtime" -> Text.time(data.getTotalPlaytimeSeconds());
            default -> null;
        };
    }

    public File file(String name) {
        return new File(platform.dataFolder(), name);
    }

    /** Online players by id. */
    public Map<UUID, PvPPlayer> onlineById() {
        Map<UUID, PvPPlayer> result = new HashMap<>();
        platform.onlinePlayers().forEach(player -> result.put(player.id(), player));
        return result;
    }

    public Platform platform() { return platform; }
    public Config config() { return config; }
    public PlayerStore players() { return players; }
    public ZoneManager zones() { return zones; }
    public EventManager event() { return event; }
    public CombatManager combat() { return combat; }
    public PlaytimeManager playtime() { return playtime; }
    public StatsManager stats() { return stats; }
    public PvPRules rules() { return rules; }
    public StatusView status() { return status; }
    public ZoneTracker zoneTracker() { return zoneTracker; }
    public PvPCommand pvpCommand() { return pvpCommand; }
    public PvPAdminCommand adminCommand() { return adminCommand; }
    public AdminLog adminLog() { return adminLog; }
}
