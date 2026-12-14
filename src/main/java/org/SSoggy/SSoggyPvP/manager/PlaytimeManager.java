package org.SSoggy.SSoggyPvP.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.SoundUtil;

public class PlaytimeManager {

    private final PvPTogglePlugin plugin;
    private BukkitTask tickTask;
    private BukkitTask saveTask;
    private volatile boolean tracking;

    // cached config values (updated on reload)
    private long cycleSeconds;
    private long forcedDebtSeconds;
    private long maxDebtSeconds;          // 0 = unlimited
    private boolean soloAccumulate;
    private boolean soloForced;
    private boolean announceDebt;
    private boolean actionbarCountdown;
    private long chatReminderInterval;    // seconds, 0 = off
    private long newPlayerGraceSeconds;   // seconds of playtime before debt can start, 0 = off
    private boolean bossbarEnabled;
    private BarColor bossbarColor;
    private BarStyle bossbarStyle;
    private String bossbarTitle;

    // active debt boss bars, one per player
    private final Map<UUID, BossBar> debtBars = new ConcurrentHashMap<>();
    // last chat reminder time (epoch seconds) per player
    private final Map<UUID, Long> lastChatReminder = new ConcurrentHashMap<>();

    public PlaytimeManager(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfigValues();
    }

    public void loadConfigValues() {
        // Fallback hierarchy for backwards compatibility: minutes-per-cycle -> hours-per-cycle -> 1 hour
        int minutesPerCycleConfig = plugin.getConfig().getInt("playtime.minutes-per-cycle", -1);
        if (minutesPerCycleConfig == -1) {
            int hoursPerCycle = plugin.getConfig().getInt("playtime.hours-per-cycle", 1);
            if (hoursPerCycle < 1) {
                plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid value for ''playtime.hours-per-cycle'' ({0}); using 1 instead.", hoursPerCycle);
                hoursPerCycle = 1;
            }
            this.cycleSeconds = (long) hoursPerCycle * 60 * 60;
        } else if (minutesPerCycleConfig < 1) {
            plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid value for ''playtime.minutes-per-cycle'' ({0}); using 60 instead.", minutesPerCycleConfig);
            this.cycleSeconds = 60L * 60;
        } else {
            this.cycleSeconds = (long) minutesPerCycleConfig * 60;
        }

        // Debt per cycle. Precedence: debt-ratio-seconds-per-minute -> forced-seconds -> forced-minutes -> 20 minutes
        int ratioPerMinute = plugin.getConfig().getInt("playtime.debt-ratio-seconds-per-minute", -1);
        if (ratioPerMinute >= 0) {
            this.forcedDebtSeconds = Math.max(0L, cycleSeconds / 60L) * ratioPerMinute;
        } else {
            int forcedSecondsConfig = plugin.getConfig().getInt("playtime.forced-seconds", -1);
            if (forcedSecondsConfig == -1) {
                int forcedMinutes = plugin.getConfig().getInt("playtime.forced-minutes", 20);
                if (forcedMinutes < 0) {
                    plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid value for ''playtime.forced-minutes'' ({0}); using 20 instead.", forcedMinutes);
                    forcedMinutes = 20;
                }
                this.forcedDebtSeconds = (long) forcedMinutes * 60;
            } else if (forcedSecondsConfig < 0) {
                plugin.getLogger().log(Level.WARNING, "[PvPToggle] Invalid value for ''playtime.forced-seconds'' ({0}); using 1200 instead.", forcedSecondsConfig);
                this.forcedDebtSeconds = 1200L;
            } else {
                this.forcedDebtSeconds = forcedSecondsConfig;
            }
        }

        long maxDebt = plugin.getConfig().getLong("playtime.max-debt-seconds", 0);
        this.maxDebtSeconds = Math.max(0, maxDebt);

        this.soloAccumulate = plugin.getConfig().getBoolean("playtime.solo-accumulate", true);
        this.soloForced = plugin.getConfig().getBoolean("playtime.solo-forced", false);
        this.announceDebt = plugin.getConfig().getBoolean("playtime.announce-debt", true);
        this.actionbarCountdown = plugin.getConfig().getBoolean("playtime.actionbar-countdown", true);
        this.chatReminderInterval = Math.max(0, plugin.getConfig().getLong("playtime.chat-reminder-interval", 0));
        this.newPlayerGraceSeconds = Math.max(0, plugin.getConfig().getInt("playtime.new-player-grace-minutes", 0)) * 60L;

        this.bossbarEnabled = plugin.getConfig().getBoolean("playtime.bossbar.enabled", true);
        this.bossbarColor = parseEnum(BarColor.class, plugin.getConfig().getString("playtime.bossbar.color"), BarColor.RED);
        this.bossbarStyle = parseEnum(BarStyle.class, plugin.getConfig().getString("playtime.bossbar.style"), BarStyle.SOLID);
        // Bukkit does not translate & codes in boss bar titles - colorize once at load
        this.bossbarTitle = org.bukkit.ChatColor.translateAlternateColorCodes('&',
                ConfigUtil.getMessage(plugin.getConfig(),
                        "playtime.bossbar.title", "&c&l⚔ Forced PvP &7— &f%time% &7remaining"));
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public void startTracking() {
        // 1 second tick
        tickTask = new BukkitRunnable() {
            @Override
            public void run() {
                updatePlayerTimesAndDebt();
            }
        }.runTaskTimer(plugin, 20L, 20L);

        // auto-save (async to avoid blocking)
        long saveIntervalTicks = plugin.getConfig().getInt("save-interval", 5) * 60L * 20L;
        saveTask = new BukkitRunnable() {
            @Override
            public void run() {
                saveDataAsync();
            }
        }.runTaskTimer(plugin, saveIntervalTicks, saveIntervalTicks);

        tracking = true;
    }

    /** Cancels and restarts the scheduled tasks, e.g. after a config reload changed save-interval. */
    public void restartTasks() {
        if (!tracking) return;
        stopTasks();
        startTracking();
    }

    private void stopTasks() {
        if (tickTask != null) tickTask.cancel();
        if (saveTask != null) saveTask.cancel();
        tickTask = null;
        saveTask = null;
    }

    private void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            plugin.getPvPManager().saveData();
            plugin.getZoneManager().saveZones();
        });
    }

    public void stopTracking() {
        stopTasks();
        tracking = false;
        clearAllDebtBars();
    }

    /** Removes per-player runtime state (boss bar, reminder timestamps) when a player quits. */
    public void handleQuit(UUID playerId) {
        BossBar bar = debtBars.remove(playerId);
        if (bar != null) bar.removeAll();
        lastChatReminder.remove(playerId);
    }

    void updatePlayerTimesAndDebt() {
        // fetch the online player collection once per tick instead of twice
        java.util.Collection<? extends Player> onlinePlayers = Bukkit.getOnlinePlayers();
        int onlinePlayerCount = onlinePlayers.size();

        for (Player player : onlinePlayers) {
            PlayerData data = plugin.getPvPManager().getPlayerData(player.getUniqueId());

            if (soloAccumulate || onlinePlayerCount >= 2) {
                data.setTotalPlaytimeSeconds(data.getTotalPlaytimeSeconds() + 1);
            }

            checkAndApplyCycleMilestones(player, data);
            decrementPlayerDebt(player, data, onlinePlayerCount);
        }
    }

    private void checkAndApplyCycleMilestones(Player player, PlayerData data) {
        if (cycleSeconds <= 0) return;
        int currentCycles = (int) (data.getTotalPlaytimeSeconds() / cycleSeconds);
        if (currentCycles <= data.getProcessedCycles()) return;

        int newCycles = currentCycles - data.getProcessedCycles();
        data.setProcessedCycles(currentCycles);

        // new-player grace period: cycles pass without debt until the player
        // has accumulated enough playtime
        if (newPlayerGraceSeconds > 0 && data.getTotalPlaytimeSeconds() < newPlayerGraceSeconds) return;

        if (player.hasPermission("pvptoggle.bypass")) return;

        long oldDebt = data.getPvpDebtSeconds();
        long newDebt = oldDebt + (long) newCycles * forcedDebtSeconds;
        if (maxDebtSeconds > 0) newDebt = Math.min(newDebt, maxDebtSeconds);
        boolean increased = newDebt > oldDebt;
        boolean alreadyInDebt = oldDebt > 0;
        data.setPvpDebtSeconds(newDebt);

        // only announce when debt actually grew (not for zero-ratio cycles or when capped)
        if (announceDebt && increased) {
            String key = alreadyInDebt ? "messages.debt-extended" : "messages.debt-started";
            String def = alreadyInDebt
                    ? "&c&l⚔ Forced PvP extended! &7Duration: &f%time%"
                    : "&c&l⚔ Forced PvP activated! &7Duration: &f%time%";
            MessageUtil.send(player, withTime(key, def, data.getPvpDebtSeconds()));
            SoundUtil.playConfigured(player, plugin.getConfig(), "debt-start");
            org.SSoggy.SSoggyPvP.util.TitleUtil.send(player, plugin.getConfig(), "debt-start",
                    "&c&l⚔ FORCED PvP ACTIVATED", "&f%time% &7of forced PvP",
                    "%time%", MessageUtil.formatTime(data.getPvpDebtSeconds()));
        }
    }

    private void decrementPlayerDebt(Player player, PlayerData data, int onlinePlayerCount) {
        if (data.getPvpDebtSeconds() <= 0 || player.hasPermission("pvptoggle.bypass")) {
            updateDebtBar(player, data);
            return;
        }

        boolean isDecreasing = soloForced || onlinePlayerCount >= 2;

        if (isDecreasing) {
            data.setPvpDebtSeconds(data.getPvpDebtSeconds() - 1);
        }

        if (data.getPvpDebtSeconds() <= 0) {
            data.setPvpDebtSeconds(0);
            MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.debt-ended",
                    "&a&l⚔ Your forced PvP period has ended!"));
            MessageUtil.sendActionBar(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.debt-ended-actionbar",
                    "&a✓ Forced PvP ended"));
            SoundUtil.playConfigured(player, plugin.getConfig(), "debt-end");
            org.SSoggy.SSoggyPvP.util.TitleUtil.send(player, plugin.getConfig(), "debt-end",
                    "&a&l✓ FORCED PvP ENDED", "&7You can toggle PvP freely again");
            lastChatReminder.remove(player.getUniqueId());
        } else {
            if (actionbarCountdown) {
                String status = isDecreasing
                        ? ConfigUtil.getMessage(plugin.getConfig(), "messages.debt-actionbar",
                                "&c⚔ Forced PvP &7| &f%time% &7remaining")
                        : ConfigUtil.getMessage(plugin.getConfig(), "messages.debt-actionbar-paused",
                                "&e⚔ Forced PvP &7(paused — solo) | &f%time% &7remaining");
                MessageUtil.sendActionBar(player, status.replace("%time%", MessageUtil.formatTime(data.getPvpDebtSeconds())));
            }
            maybeSendChatReminder(player, data);
        }

        updateDebtBar(player, data);
    }

    private void maybeSendChatReminder(Player player, PlayerData data) {
        if (chatReminderInterval <= 0) return;
        long nowSec = System.currentTimeMillis() / 1000;
        long last = lastChatReminder.getOrDefault(player.getUniqueId(), 0L);
        if (nowSec - last >= chatReminderInterval) {
            lastChatReminder.put(player.getUniqueId(), nowSec);
            MessageUtil.send(player, withTime("messages.debt-reminder",
                    "&c⚔ Forced PvP remaining: &f%time%", data.getPvpDebtSeconds()));
        }
    }

    private void updateDebtBar(Player player, PlayerData data) {
        UUID id = player.getUniqueId();
        long debt = data.getPvpDebtSeconds();

        // remove the bar when disabled (e.g. after a reload), debt is gone, or bypassed
        if (!bossbarEnabled || debt <= 0 || player.hasPermission("pvptoggle.bypass")) {
            BossBar old = debtBars.remove(id);
            if (old != null) old.removeAll();
            return;
        }

        BossBar bar = debtBars.computeIfAbsent(id, k -> {
            BossBar created = Bukkit.createBossBar("", bossbarColor, bossbarStyle);
            created.addPlayer(player);
            return created;
        });
        // re-apply appearance so config reloads affect existing bars too
        bar.setColor(bossbarColor);
        bar.setStyle(bossbarStyle);
        bar.setTitle(bossbarTitle.replace("%time%", MessageUtil.formatTime(debt)));
        // full bar at the per-cycle debt amount (or current debt when extended beyond it)
        double full = Math.max(forcedDebtSeconds, debt);
        bar.setProgress(full <= 0 ? 0 : Math.max(0, Math.min(1, debt / full)));
    }

    private void clearAllDebtBars() {
        for (BossBar bar : debtBars.values()) {
            bar.removeAll();
        }
        debtBars.clear();
        lastChatReminder.clear();
    }

    private String withTime(String key, String def, long seconds) {
        return ConfigUtil.getMessage(plugin.getConfig(), key, def)
                .replace("%time%", MessageUtil.formatTime(seconds));
    }

    // exposed for tests / status display
    public long getCycleSeconds() {
        return cycleSeconds;
    }

    public long getForcedDebtSeconds() {
        return forcedDebtSeconds;
    }

    public long getNewPlayerGraceSeconds() {
        return newPlayerGraceSeconds;
    }
}
