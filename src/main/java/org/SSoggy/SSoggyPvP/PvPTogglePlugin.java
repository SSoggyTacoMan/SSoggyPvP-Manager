package org.SSoggy.SSoggyPvP;

import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import org.SSoggy.SSoggyPvP.command.PvPAdminCommand;
import org.SSoggy.SSoggyPvP.command.PvPCommand;
import org.SSoggy.SSoggyPvP.listener.CombatListener;
import org.SSoggy.SSoggyPvP.listener.DeathListener;
import org.SSoggy.SSoggyPvP.listener.MenuListener;
import org.SSoggy.SSoggyPvP.listener.PlayerListener;
import org.SSoggy.SSoggyPvP.listener.ZoneListener;
import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ScoreboardManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.LegacyDataMigration;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.SSoggy.SSoggyPvP.util.SoundUtil;
import org.SSoggy.SSoggyPvP.util.UpdateChecker;

public class PvPTogglePlugin extends JavaPlugin {

    private PvPManager pvpManager;
    private ZoneManager zoneManager;
    private PlaytimeManager playtimeManager;
    private ScoreboardManager scoreboardManager;
    private ZoneListener zoneListener;
    private MenuListener menuListener;
    private PvPCommand pvpCommand;

    @Override
    public void onEnable() {
        SentrySupport.init(getServer().getLogger(), getLogger(), getDescription().getVersion());
        if (!LegacyDataMigration.run(getDataFolder(), getLogger())) {
            getLogger().severe("Not starting without your old data. Fix the problem above and restart.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (getServer().getPluginManager().getPlugin(LegacyDataMigration.OLD_PLUGIN_NAME) != null) {
            getLogger().severe("The old " + LegacyDataMigration.OLD_PLUGIN_NAME
                    + " is still installed. Delete its jar, both plugins use the same commands.");
        }
        saveDefaultConfig();

        pvpManager = new PvPManager(this);
        zoneManager = new ZoneManager(this);
        playtimeManager = new PlaytimeManager(this);
        scoreboardManager = new ScoreboardManager(this);
        pvpManager.loadData();
        zoneManager.loadZones();

        zoneListener = new ZoneListener(this);
        menuListener = new MenuListener(this);
        register(zoneListener);
        register(menuListener);
        register(new CombatListener(this));
        register(new PlayerListener(this));
        register(new DeathListener(this));

        pvpCommand = new PvPCommand(this);
        register("pvp", pvpCommand);
        register("pvpadmin", new PvPAdminCommand(this));
        applyPermissionMessage();
        SoundUtil.warnAboutUnknownSounds(getConfig(), getLogger());

        playtimeManager.start();
        scoreboardManager.start();
        zoneListener.start();
        menuListener.start();

        if (getConfig().getBoolean("check-for-updates")) {
            UpdateChecker updateChecker = new UpdateChecker(this);
            register(updateChecker);
            updateChecker.check();
        }
    }

    @Override
    public void onDisable() {
        if (menuListener != null) menuListener.stop();
        if (zoneListener != null) zoneListener.stop();
        if (playtimeManager != null) playtimeManager.stop();
        if (scoreboardManager != null) scoreboardManager.stop();
        // not async: the server is about to exit
        if (pvpManager != null) pvpManager.saveData();
        if (zoneManager != null) zoneManager.saveZones();
        SentrySupport.close();
    }

    /** Re-reads config.yml and zones.yml and applies them to everything that is running. */
    public void reloadPluginConfig() {
        reloadConfig();
        pvpManager.loadConfigValues();
        zoneManager.loadZones();
        playtimeManager.stop();
        playtimeManager.loadConfigValues();
        playtimeManager.start();
        scoreboardManager.loadConfigValues();
        zoneListener.loadConfig();
        applyPermissionMessage();
        SoundUtil.warnAboutUnknownSounds(getConfig(), getLogger());
    }

    private void register(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = getCommand(name);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    /** The server checks command permissions itself, so it has to be told our message. */
    private void applyPermissionMessage() {
        String message = MessageUtil.colorize(ConfigUtil.getMessage(getConfig(), "messages.no-permission"));
        getCommand("pvp").setPermissionMessage(message);
        getCommand("pvpadmin").setPermissionMessage(message);
    }

    public PvPManager getPvPManager() { return pvpManager; }
    public ZoneManager getZoneManager() { return zoneManager; }
    public PlaytimeManager getPlaytimeManager() { return playtimeManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public PvPCommand getPvPCommand() { return pvpCommand; }
}
