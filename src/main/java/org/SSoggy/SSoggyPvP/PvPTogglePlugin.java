package org.SSoggy.SSoggyPvP;

import java.util.Objects;
import java.util.logging.Level;

import org.bukkit.plugin.java.JavaPlugin;

import org.SSoggy.SSoggyPvP.command.PvPAdminCommand;
import org.SSoggy.SSoggyPvP.command.PvPCommand;
import org.SSoggy.SSoggyPvP.config.ConfigMigrator;
import org.SSoggy.SSoggyPvP.listener.CombatListener;
import org.SSoggy.SSoggyPvP.listener.DeathListener;
import org.SSoggy.SSoggyPvP.listener.MenuListener;
import org.SSoggy.SSoggyPvP.listener.PlayerListener;
import org.SSoggy.SSoggyPvP.listener.ZoneListener;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ScoreboardManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.util.UpdateChecker;

public class PvPTogglePlugin extends JavaPlugin {

    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private PlaytimeManager playtimeManager;
    private ScoreboardManager scoreboardManager;
    private PvPCommand pvpCommand;

    // store listener refs for config reloads
    private CombatListener combatListener;
    private ZoneListener zoneListener;
    private DeathListener deathListener;
    private MenuListener menuListener;
    private UpdateChecker updateChecker;

    @Override
    public void onEnable() {
        String version = getDescription().getVersion();
        getServer().getConsoleSender().sendMessage("");
        getServer().getConsoleSender().sendMessage("§b ____       _            ____       ____");
        getServer().getConsoleSender().sendMessage("§b|  _ \\ ___ | | __ _ _ __|  _ \\__   _|  _ \\");
        getServer().getConsoleSender().sendMessage("§b| |_) / _ \\| |/ _` | '__| |_) \\ \\ / / |_) |");
        getServer().getConsoleSender().sendMessage("§b|  __/ (_) | | (_| | |  |  __/ \\ V /|  __/");
        getServer().getConsoleSender().sendMessage("§b|_|   \\___/|_|\\__,_|_|  |_|     \\_/ |_|");
        getServer().getConsoleSender().sendMessage("§7  SSoggyPvP-Manager §fv" + version + " §7| §aBukkit/Spigot/Paper/Purpur");
        getServer().getConsoleSender().sendMessage("");

        saveDefaultConfig();
        ConfigMigrator.migrate(getDataFolder(), "config.yml", getLogger());

        pvpManager      = new PvPManager(this);
        zoneManager     = new ZoneManager(this);
        playtimeManager = new PlaytimeManager(this);
        scoreboardManager = new ScoreboardManager(this);
        pvpManager.loadData();
        zoneManager.loadZones();

        // listeners
        combatListener = new CombatListener(this);
        zoneListener = new ZoneListener(this);
        deathListener = new DeathListener(this);
        menuListener = new MenuListener(this);
        getServer().getPluginManager().registerEvents(combatListener, this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(zoneListener, this);
        getServer().getPluginManager().registerEvents(deathListener, this);
        getServer().getPluginManager().registerEvents(menuListener, this);
        zoneListener.startPreviewTask();
        menuListener.startRefreshTask();
        scoreboardManager.start();

        // commands
        pvpCommand = new PvPCommand(this);
        Objects.requireNonNull(getCommand("pvp")).setExecutor(pvpCommand);
        Objects.requireNonNull(getCommand("pvp")).setTabCompleter(pvpCommand);

        PvPAdminCommand adminCmd = new PvPAdminCommand(this);
        Objects.requireNonNull(getCommand("pvpadmin")).setExecutor(adminCmd);
        Objects.requireNonNull(getCommand("pvpadmin")).setTabCompleter(adminCmd);

        playtimeManager.startTracking();

        if (getConfig().getBoolean("check-for-updates", true)) {
            updateChecker = new UpdateChecker(this);
            getServer().getPluginManager().registerEvents(updateChecker, this);
            updateChecker.check();
        }

        getLogger().log(Level.INFO, "SSoggyPvP-Manager v{0} enabled!", getDescription().getVersion());
    }

    @Override
    public void onDisable() {
        if (playtimeManager != null) playtimeManager.stopTracking();
        if (zoneListener != null) zoneListener.stopPreviewTask();
        if (menuListener != null) menuListener.stopRefreshTask();
        if (scoreboardManager != null) scoreboardManager.stop();
        if (updateChecker != null) updateChecker.stop();

        // sync saves on shutdown so data is persisted
        // async saves are fine during normal operation, but shutdown must finish writes
        if (pvpManager != null)  pvpManager.saveData();
        if (zoneManager != null) zoneManager.saveZones();

        getLogger().info("PvPToggle disabled, data saved.");
    }
    
    public void reloadPluginConfig() {
        // if an admin dropped an old config back in place, migrate it before reloading
        ConfigMigrator.migrate(getDataFolder(), "config.yml", getLogger());
        reloadConfig();

        // reload cached config values in managers and listeners
        if (pvpManager != null)      pvpManager.loadConfigValues();
        if (playtimeManager != null) {
            playtimeManager.loadConfigValues();
            playtimeManager.restartTasks(); // pick up a changed save-interval
        }
        if (zoneManager != null)     zoneManager.loadZones();
        if (scoreboardManager != null) scoreboardManager.loadConfigValues();
        if (combatListener != null)  combatListener.loadConfig();
        if (zoneListener != null)    zoneListener.loadConfig();
        if (deathListener != null)   deathListener.loadConfig();
    }

    public PvPManager      getPvPManager()      { return pvpManager; }
    public ZoneManager     getZoneManager()     { return zoneManager; }
    public PlaytimeManager getPlaytimeManager() { return playtimeManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public PvPCommand      getPvPCommand()      { return pvpCommand; }
}
