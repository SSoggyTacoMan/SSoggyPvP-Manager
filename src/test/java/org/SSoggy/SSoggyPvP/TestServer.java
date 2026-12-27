package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.mockito.MockedStatic;

import org.SSoggy.SSoggyPvP.manager.PlaytimeManager;
import org.SSoggy.SSoggyPvP.manager.PvPManager;
import org.SSoggy.SSoggyPvP.manager.ScoreboardManager;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Real managers and the real bundled config.yml on top of a mocked Bukkit. */
public final class TestServer implements AutoCloseable {

    /** What the server owner has in their own config.yml; everything else comes from the jar. */
    public final YamlConfiguration config = new YamlConfiguration();
    public final PvPTogglePlugin plugin = mock(PvPTogglePlugin.class);
    public final BukkitScheduler scheduler = mock(BukkitScheduler.class);
    public final MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
    public final List<Player> online = new ArrayList<>();
    public final List<BossBar> bossBars = new ArrayList<>();
    public final List<String> log = new ArrayList<>();
    public final World world = world("world");
    public final PvPManager pvp;
    public final ZoneManager zones;
    public final PlaytimeManager playtime;
    public final ScoreboardManager scoreboards;

    public TestServer(File dataFolder) {
        config.setDefaults(bundledConfig());
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getDataFolder()).thenReturn(dataFolder);
        when(plugin.getName()).thenReturn("SSoggyPvP-Manager");
        when(plugin.getLogger()).thenReturn(recordingLogger());
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        bukkit.when(Bukkit::getOnlinePlayers).thenReturn(online);
        bukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                .thenAnswer(call -> {
                    BossBar bar = mock(BossBar.class);
                    bossBars.add(bar);
                    return bar;
                });

        pvp = new PvPManager(plugin);
        zones = new ZoneManager(plugin);
        playtime = new PlaytimeManager(plugin);
        scoreboards = mock(ScoreboardManager.class);
        when(plugin.getPvPManager()).thenReturn(pvp);
        when(plugin.getZoneManager()).thenReturn(zones);
        when(plugin.getPlaytimeManager()).thenReturn(playtime);
        when(plugin.getScoreboardManager()).thenReturn(scoreboards);
    }

    public static YamlConfiguration bundledConfig() {
        try (Reader reader = new InputStreamReader(
                TestServer.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private Logger recordingLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord entry) {
                log.add(new java.util.logging.SimpleFormatter().formatMessage(entry));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        return logger;
    }

    public static World world(String name) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        return world;
    }

    /** Adds an online player standing at 0, 64, 0. */
    public Player join(String name) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)));
        when(player.getName()).thenReturn(name);
        when(player.isOnline()).thenReturn(true);
        when(player.spigot()).thenReturn(mock(Player.Spigot.class));
        place(player, world, 0, 64, 0);
        online.add(player);
        return player;
    }

    public static void place(Player player, World world, int x, int y, int z) {
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, x, y, z));
    }

    public PlayerData data(Player player) {
        return pvp.getPlayerData(player.getUniqueId());
    }

    /** Creates a zone from 100,0,100 to 110,255,110. */
    public void createZone(String name, World world) {
        UUID admin = UUID.randomUUID();
        zones.setPosition(admin, 0, new Location(world, 110, 255, 100));
        zones.setPosition(admin, 1, new Location(world, 100, 0, 110));
        if (!zones.createZone(name, admin)) throw new IllegalStateException("zone not created");
    }

    @Override
    public void close() {
        bukkit.close();
    }
}
