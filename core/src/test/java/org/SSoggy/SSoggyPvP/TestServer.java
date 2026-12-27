package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.platform.Platform;
import org.SSoggy.SSoggyPvP.util.Text;

/** The real core with the real bundled config on a pretend server. */
public final class TestServer implements Platform {

    public final File folder;
    public final List<FakePlayer> online = new ArrayList<>();
    public final List<String> log = new ArrayList<>();
    public final List<String> broadcasts = new ArrayList<>();
    public final List<String> consoleOutput = new ArrayList<>();
    public final PvPCore core;
    public long now = 1_000_000_000L;
    private final Logger logger = Logger.getAnonymousLogger();

    public TestServer(File folder) {
        this.folder = folder;
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord entry) {
                log.add(new SimpleFormatter().formatMessage(entry));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        core = new PvPCore(this);
        core.combat().setClock(() -> now);
        core.rules().setClock(() -> now);
        core.stats().setClock(() -> now);
        set("check-for-updates", false);
        core.start();
    }

    /** Changes settings as if config.yml had been edited and reloaded. */
    public void set(Object... keysAndValues) {
        Config config = core.config();
        for (int i = 0; i < keysAndValues.length; i += 2) config.set((String) keysAndValues[i], keysAndValues[i + 1]);
        core.useConfig(config);
    }

    public FakePlayer join(String name) {
        FakePlayer player = new FakePlayer(name);
        online.add(player);
        core.onJoin(player);
        return player;
    }

    public FakePlayer joinAdmin(String name) {
        FakePlayer player = join(name);
        player.permissions.add(PvPCore.ADMIN_PERMISSION);
        return player;
    }

    public void quit(FakePlayer player) {
        core.onQuit(player);
        online.remove(player);
        player.online = false;
    }

    public void ticks(int count) {
        for (int i = 0; i < count; i++) {
            now += 50;
            core.tick();
        }
    }

    public void seconds(int count) {
        ticks(count * 20);
    }

    public PlayerData data(FakePlayer player) {
        return core.players().get(player);
    }

    public PvPState state(FakePlayer player) {
        return core.rules().stateOf(player);
    }

    /** Hits as an attack would: returns true when it did damage. */
    public boolean hit(FakePlayer attacker, FakePlayer victim) {
        if (core.combat().blocksAttack(attacker, victim)) return false;
        core.combat().onHit(attacker, victim);
        return true;
    }

    /** A 11x11 zone from 100, 0, 100 to 110, 255, 110 in "world". */
    public void zone(String name, PvPZone.Type type) {
        core.zones().put(PvPZone.between(name, type, "world", new int[]{110, 0, 100}, new int[]{100, 255, 110}));
    }

    public static void enterZone(FakePlayer player) {
        player.moveTo(105, 64, 105);
    }

    public void pvp(FakePlayer player, String line) {
        core.pvpCommand().run(player, words(line));
    }

    public void admin(CommandSource source, String line) {
        core.adminCommand().run(source, words(line));
    }

    private static String[] words(String line) {
        return line.isEmpty() ? new String[0] : line.split(" ");
    }

    public CommandSource console() {
        return new CommandSource() {
            @Override
            public String name() {
                return "CONSOLE";
            }

            @Override
            public boolean hasPermission(String permission) {
                return true;
            }

            @Override
            public void send(String text) {
                consoleOutput.add(Text.stripColor(text));
            }
        };
    }

    @Override public String version() { return "2.3.0"; }
    @Override public File configFolder() { return folder; }
    @Override public File dataFolder() { return folder; }
    @Override public Logger logger() { return logger; }
    @Override public Collection<FakePlayer> onlinePlayers() { return List.copyOf(online); }
    @Override public UUID findOfflinePlayer(String name) { return null; }
    @Override public void broadcast(String text) { broadcasts.add(Text.stripColor(text)); }
    @Override public void runAsync(Runnable task) { task.run(); }
    @Override public void configChanged() {}
}
