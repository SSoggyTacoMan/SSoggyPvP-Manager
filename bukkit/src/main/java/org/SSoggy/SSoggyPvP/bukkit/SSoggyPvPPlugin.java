package org.SSoggy.SSoggyPvP.bukkit;

import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.util.ErrorReporter;
import org.SSoggy.SSoggyPvP.util.LegacyDataMigration;

/** Runs the shared code on Paper, Purpur and Spigot. */
public final class SSoggyPvPPlugin extends JavaPlugin {

    private BukkitPlatform platform;
    private PvPCore core;
    private BukkitTask tickTask;
    private Handler errorHandler;
    private PlaceholderHook placeholderHook;

    @Override
    public void onEnable() {
        startErrorReporting();
        if (!LegacyDataMigration.run(getDataFolder(), getLogger())) {
            getLogger().severe("Not starting without your old data. Fix the problem above and restart.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (getServer().getPluginManager().getPlugin(LegacyDataMigration.OLD_PLUGIN_NAME) != null) {
            getLogger().severe("The old " + LegacyDataMigration.OLD_PLUGIN_NAME
                    + " is still installed. Delete its jar, both plugins use the same commands.");
        }

        platform = new BukkitPlatform(this);
        core = new PvPCore(platform);
        platform.setCore(core);
        core.start();

        getServer().getPluginManager().registerEvents(new CombatListener(platform, core), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(platform, core), this);
        for (Player player : getServer().getOnlinePlayers()) {
            core.onJoin(platform.add(player)); // after a /reload
        }
        tickTask = getServer().getScheduler().runTaskTimer(this, core::tick, 1L, 1L);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            placeholderHook = new PlaceholderHook(platform, core);
            placeholderHook.register();
        }
    }

    @Override
    public void onDisable() {
        if (placeholderHook != null) placeholderHook.unregister();
        if (tickTask != null) tickTask.cancel();
        if (core != null) core.stop();
        if (errorHandler != null) getServer().getLogger().removeHandler(errorHandler);
        ErrorReporter.stop();
    }

    /** Watches the server log, where Bukkit reports exceptions from events, commands and tasks. */
    private void startErrorReporting() {
        ErrorReporter.start(getLogger(), "bukkit", getDescription().getVersion());
        if (!ErrorReporter.isActive()) return;
        errorHandler = new Handler() {
            @Override
            public void publish(LogRecord entry) {
                if (entry.getThrown() != null && entry.getLevel().intValue() >= Level.WARNING.intValue()) {
                    ErrorReporter.report(entry.getThrown());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        getServer().getLogger().addHandler(errorHandler);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equals("pvpadmin")) core.adminCommand().run(source(sender), args);
        else core.pvpCommand().run(source(sender), args);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return command.getName().equals("pvpadmin")
                ? core.adminCommand().complete(source(sender), args)
                : core.pvpCommand().complete(source(sender), args);
    }

    private CommandSource source(CommandSender sender) {
        if (sender instanceof Player player) return platform.player(player);
        return new CommandSource() {
            @Override
            public String name() {
                return sender.getName();
            }

            @Override
            public boolean hasPermission(String permission) {
                return sender.hasPermission(permission);
            }

            @Override
            public void send(String text) {
                sender.sendMessage(text);
            }
        };
    }
}
