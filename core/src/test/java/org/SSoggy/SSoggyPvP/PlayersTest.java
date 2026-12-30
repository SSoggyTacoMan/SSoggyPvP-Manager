package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.manager.StatusView;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Saved data, stats, commands and what players see. */
class PlayersTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer alice;
    private FakePlayer bob;
    private Path file;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        alice = server.joinAdmin("Alice");
        bob = server.join("Bob");
        file = folder.toPath().resolve("playerdata.yml");
    }

    @Test
    void dataSurvivesARestart() {
        PlayerData data = server.data(bob);
        data.setPvpEnabled(true);
        data.setTotalPlaytimeSeconds(5000);
        data.setProcessedCycles(1);
        data.setCycleProgressSeconds(1400);
        data.setPvpDebtSeconds(77);
        data.setScoreboardEnabled(false);
        data.setKills(9);
        data.setDeaths(4);
        data.setStreak(6);
        data.setStreak(2);
        server.core.stop();

        PlayerData loaded = new TestServer(folder).core.players().get(bob.id());
        assertEquals("Bob", loaded.getName());
        assertTrue(loaded.isPvpEnabled());
        assertEquals(5000, loaded.getTotalPlaytimeSeconds());
        assertEquals(1400, loaded.getCycleProgressSeconds());
        assertEquals(77, loaded.getPvpDebtSeconds());
        assertFalse(loaded.isScoreboardEnabled());
        assertEquals(List.of(9, 4, 2, 6), List.of(loaded.getKills(), loaded.getDeaths(), loaded.getStreak(), loaded.getBestStreak()));
    }

    @Test
    void dataFrom22LoadsWithoutTheNewFields() throws IOException {
        Files.writeString(file, """
                players:
                  not-a-uuid:
                    pvp-enabled: true
                  %s:
                    pvp-enabled: true
                    total-playtime-seconds: 50
                    processed-cycles: 0
                    pvp-debt-seconds: 10
                """.formatted(bob.id()));
        TestServer restarted = new TestServer(folder);
        PlayerData data = restarted.core.players().get(bob.id());
        assertTrue(data.isPvpEnabled() && data.isScoreboardEnabled());
        assertEquals(PlayerData.PROGRESS_UNKNOWN, data.getCycleProgressSeconds());
        assertEquals(1, restarted.core.players().all().size());
        assertTrue(restarted.log.stream().anyMatch(line -> line.contains("not-a-uuid")));
    }

    @Test
    void brokenDataIsBackedUpAndOriginalFilePreserved() throws IOException {
        String broken = "players:\n  \"unclosed: {{{\n";
        Files.writeString(file, broken);
        new TestServer(folder).core.stop();
        File[] backups = folder.listFiles((dir, name) -> name.startsWith("playerdata.yml.broken-"));
        assertEquals(1, backups.length);
        assertEquals(broken, Files.readString(backups[0].toPath()));
        assertEquals(broken, Files.readString(file));
    }

    @Test
    void fileWithoutReadPermissionIsNeverReplaced() throws IOException {
        Files.writeString(file, "players: {}\n");
        assumeTrue(file.toFile().setReadable(false) && !file.toFile().canRead(), "needs file permissions, and not root");
        TestServer restarted = new TestServer(folder);
        restarted.core.stop();
        assertTrue(file.toFile().setReadable(true));
        assertEquals("players: {}\n", Files.readString(file));
        assertTrue(restarted.log.stream().anyMatch(line -> line.contains("Refusing to overwrite playerdata.yml")));
    }

    @Test
    void quittingSavesSoonAndAutosaveRuns() throws IOException {
        server.data(bob).setPvpDebtSeconds(123);
        server.quit(bob);
        assertFalse(Files.exists(file));
        server.ticks(60);
        assertTrue(Files.readString(file).contains("pvp-debt-seconds: 123"));

        Files.delete(file);
        server.seconds(5 * 60);
        assertTrue(Files.exists(file));
    }

    @Test
    void reloadKeepsTheOldSettingsWhenConfigYmlIsBroken() throws IOException {
        Path config = folder.toPath().resolve("config.yml");
        Files.writeString(config, "combat-tag:\n  seconds: 3\n");
        server.admin(alice, "reload");
        assertTrue(alice.readChat().contains("Reloaded"));
        assertEquals(3, server.core.config().getLong("combat-tag.seconds"));
        Files.writeString(config, "combat-tag: \"oops\n");
        server.admin(alice, "reload");
        assertTrue(alice.readChat().contains("has a mistake"));
        assertEquals(3, server.core.config().getLong("combat-tag.seconds"));
    }

    @Test
    void killsStreaksAndRepeatKills() {
        server.set("kill-feed.streak-every", 2, "playtime.kill-reduces-debt-seconds", 60);
        server.data(alice).setPvpDebtSeconds(100);
        server.core.onDeath(bob, alice);
        server.core.onDeath(bob, alice); // farming
        assertEquals(1, server.data(alice).getKills());
        assertEquals(40, server.data(alice).getPvpDebtSeconds());

        server.seconds(5 * 60);
        server.core.onDeath(bob, alice);
        assertEquals(2, server.data(alice).getStreak());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("Alice is on a streak of 2")));
        server.core.onDeath(alice, bob);
        assertEquals(0, server.data(alice).getStreak());
        assertEquals(2, server.data(alice).getBestStreak());
    }

    @Test
    void deathAnnouncements() {
        server.core.onDeath(bob, null);
        assertEquals(List.of(), server.broadcasts);
        server.core.onDeath(bob, alice);
        assertEquals("⚔ Alice killed Bob at 0, 64, 0 in world", server.broadcasts.get(0));
        server.broadcasts.clear();
        server.data(bob).setPvpDebtSeconds(30);
        server.core.onDeath(bob, null);
        assertEquals(List.of("☠ Bob died while PvP was forced on by playtime debt"), server.broadcasts);
        server.set("kill-feed.enabled", false, "kill-feed.forced-deaths", false);
        server.core.onDeath(bob, alice);
        assertEquals(1, server.broadcasts.size());
    }

    @Test
    void statsTopAndList() {
        server.pvp(alice, "top");
        assertTrue(alice.readChat().contains("Nobody has killed"));
        server.core.onDeath(bob, alice);
        server.pvp(bob, "stats alice");
        assertTrue(bob.readChat().contains("PvP stats of Alice\nKills: 1\nDeaths: 0\nKills per death: 1.00"));
        server.core.pvpCommand().run(server.console(), new String[]{"top"});
        assertTrue(server.consoleOutput.contains("1. Alice - 1 kills, 0 deaths"));

        server.pvp(bob, "list");
        assertTrue(bob.readChat().contains("Nobody has PvP on"));
        server.data(alice).setPvpEnabled(true);
        server.pvp(bob, "list");
        assertTrue(bob.readChat().contains("1 player(s): Alice"));
        bob.hiddenPlayers.add(alice); // vanished
        server.pvp(bob, "list");
        assertTrue(bob.readChat().contains("Nobody has PvP on"));
        server.pvp(bob, "stats Ghost");
        assertTrue(bob.readChat().contains("'Ghost' has never joined"));
    }

    @Test
    void statusAndSidebarListWhatApplies() {
        server.pvp(bob, "");
        assertEquals("PvP status\nPvP: off\nNext forced PvP: 1h 0s\nKills: 0 (streak 0)\nPlaytime: 0s", bob.readChat());
        server.data(bob).setPvpDebtSeconds(60);
        server.set("status.playtime", "", "playtime.min-players", 9);
        server.seconds(1);
        assertEquals(List.of("PvP: on", "Forced by: playtime debt", "Your toggle: off", "Time left: 1m 0s", "Kills: 0 (streak 0)"), bob.sidebar);
        server.pvp(bob, "board");
        assertNull(bob.sidebar);
        server.set("scoreboard.enabled", false);
        bob.readChat();
        server.pvp(bob, "board");
        assertTrue(bob.readChat().contains("disabled on this server"));
    }

    @Test
    void menuButtons() {
        server.pvp(bob, "menu");
        assertEquals(Menu.Icon.OFF, bob.menu.items().get(StatusView.SLOT_TOGGLE).icon());
        server.core.status().click(bob, StatusView.SLOT_TOGGLE);
        assertEquals(Menu.Icon.ON, bob.menu.items().get(StatusView.SLOT_TOGGLE).icon());
        server.core.status().click(bob, StatusView.SLOT_SIDEBAR);
        assertFalse(server.data(bob).isScoreboardEnabled());
        server.core.status().click(bob, 40); // the player's own inventory

        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(bob);
        server.ticks(10); // open menus stay up to date
        assertEquals("§7You are inside §farena", bob.menu.items().get(StatusView.SLOT_ZONE).lore().get(0));

        server.core.status().click(bob, StatusView.SLOT_CLOSE);
        assertNotNull(bob.menu);
        server.ticks(1);
        assertNull(bob.menu);
        server.set("gui.enabled", false);
        server.pvp(bob, "gui");
        assertTrue(bob.readChat().contains("menu is disabled"));
    }

    @Test
    void stoppingCleansUpWhatPlayersSee() {
        server.data(bob).setPvpDebtSeconds(60);
        server.seconds(1);
        server.pvp(bob, "menu");
        assertTrue(bob.bars.containsKey(Bar.DEBT));
        server.core.stop();
        assertTrue(bob.bars.isEmpty());
        assertNull(bob.menu);
        assertNull(bob.sidebar);
    }

    @Test
    void adminPlayerCommands() {
        server.quit(bob);
        server.admin(alice, "player bob setdebt 1h30m");
        assertEquals(5400, server.data(bob).getPvpDebtSeconds());
        assertTrue(alice.readChat().contains("of Bob to 1h 30m 0s"));
        server.admin(alice, "player bob setdebt banana");
        assertTrue(alice.readChat().contains("Durations look like"));
        server.admin(alice, "player bob setpvp ON");
        assertTrue(server.data(bob).isPvpEnabled());
        server.admin(alice, "player bob info");
        assertTrue(alice.readChat().contains("Forced PvP debt: 1h 30m 0s"));
        server.admin(alice, "player bob reset");
        assertEquals(0, server.data(bob).getPvpDebtSeconds());
        assertEquals("Bob", server.data(bob).getName());
        server.admin(alice, "player Ghost info");
        assertTrue(alice.readChat().contains("never joined"));

        alice.permissions.add(PvPCore.BYPASS_PERMISSION);
        server.admin(alice, "player Alice setdebt 5m");
        assertTrue(alice.readChat().contains("no effect right now"));
    }

    @Test
    void adminChangesAreLogged() {
        server.admin(alice, "log");
        assertTrue(alice.readChat().contains("No admin changes"));
        server.admin(alice, "player Bob setdebt 20m");
        server.admin(alice, "player Bob info");
        server.admin(server.console(), "event truce 5m");
        server.admin(alice, "log 5");
        String chat = alice.readChat();
        assertTrue(chat.contains("Alice: player Bob setdebt 20m") && chat.contains("CONSOLE: event truce 5m"), chat);
        assertFalse(chat.contains("info"));
    }

    @Test
    void permissionsAndConsole() {
        server.admin(bob, "reload");
        assertTrue(bob.readChat().contains("don't have permission"));
        assertEquals(List.of(), server.core.adminCommand().complete(bob, new String[]{""}));
        server.core.pvpCommand().run(server.console(), new String[]{"on"});
        server.admin(server.console(), "wand");
        assertEquals(List.of("Only players can use this command.", "Only players can use this command."), server.consoleOutput);
        for (String line : List.of("zone", "zone bogus x", "player Bob", "player Bob bogus", "event", "event pvp soon", "log x")) {
            server.admin(alice, line);
            assertTrue(alice.readChat().contains("Usage: /pvpadmin " + line.split(" ")[0]), line);
        }
        server.pvp(bob, "bogus");
        assertTrue(bob.readChat().contains("Usage: /pvp <on|off"));
    }

    @Test
    void tabCompletion() {
        server.zone("Arena", PvPZone.Type.PVP);
        Map<String, List<String>> expected = Map.of(
                "", List.of("wand", "zone", "player", "event", "log", "reload"),
                "zone delete a", List.of("Arena"),
                "zone create x s", List.of("safe"),
                "zone type Arena ", List.of("pvp", "safe"),
                "player b", List.of("Bob"),
                "player Bob setpvp ", List.of("on", "off"),
                "player Bob setdebt 2", List.of("20m"),
                "event t", List.of("truce"),
                "reload ", List.of());
        expected.forEach((typed, options) -> assertEquals(options,
                server.core.adminCommand().complete(alice, typed.split(" ", -1)), typed));
        assertEquals(List.of("on", "off"), server.core.pvpCommand().complete(bob, new String[]{"O"}));
        assertEquals(List.of("Alice"), server.core.pvpCommand().complete(bob, new String[]{"stats", "a"}));
    }

    @Test
    void joiningRemindsOfDebtAndPlaceholdersWork() {
        server.data(bob).setPvpDebtSeconds(100);
        server.quit(bob);
        server.set("playtime.min-players", 5);
        bob = server.join("Bob");
        server.seconds(2);
        assertTrue(bob.readChat().contains("still have 1m 40s"));
        assertEquals("1m 40s", server.core.placeholder(bob, "debt"));
        assertEquals("playtime debt", server.core.placeholder(bob, "REASON"));
        assertEquals("true", server.core.placeholder(bob, "forced"));
        assertNull(server.core.placeholder(bob, "nope"));
    }

    @Test
    void emptyMessagesAreNotSent() {
        server.set("messages.pvp-enabled", "");
        server.pvp(bob, "on");
        assertEquals(List.of(), bob.chat);
        assertNull(bob.actionBar);
    }

    @Test
    void disablingGuiOnReloadClosesOpenMenusAndBlocksClicks() {
        server.pvp(bob, "menu");
        assertNotNull(bob.menu);
        server.set("gui.enabled", false);
        assertNull(bob.menu);
        server.core.status().click(bob, StatusView.SLOT_TOGGLE);
        assertFalse(server.data(bob).isPvpEnabled());
        assertTrue(bob.readChat().contains("menu is disabled"));
    }

    @Test
    void nextForcedAndDebtPlaceholdersRespectApplicability() {
        server.data(bob).setPvpDebtSeconds(120);
        bob.permissions.add(PvPCore.BYPASS_PERMISSION);
        assertEquals("0s", server.core.placeholder(bob, "debt"));
        assertEquals("", server.core.placeholder(bob, "next_forced"));
        server.set("playtime.enabled", false);
        bob.permissions.remove(PvPCore.BYPASS_PERMISSION);
        assertEquals("0s", server.core.placeholder(bob, "debt"));
        assertEquals("", server.core.placeholder(bob, "next_forced"));
    }

    @Test
    void toggleAndSidebarRequestSave() throws IOException {
        server.pvp(bob, "on");
        server.pvp(bob, "board");
        assertFalse(Files.exists(file));
        server.ticks(60);
        String saved = Files.readString(file);
        assertTrue(saved.contains("pvp-enabled: true"));
        assertTrue(saved.contains("scoreboard: false"));
    }

    @Test
    void logCommandAcceptsPlainIntegersOnly() {
        server.admin(alice, "event truce 5m");
        server.admin(alice, "log 5m");
        assertTrue(alice.readChat().contains("Usage: /pvpadmin log [lines]"));
        server.admin(alice, "log 1000000000");
        assertTrue(alice.readChat().contains("event truce 5m"));
    }

    @Test
    void zoneCreateArgFiveAndUsePermissionCompletion() {
        assertEquals(List.of("full-height"),
                server.core.adminCommand().complete(alice, new String[]{"zone", "create", "a", "safe", ""}));
        assertEquals(List.of("pvp", "safe"),
                server.core.adminCommand().complete(alice, new String[]{"zone", "create", "a", "full-height", ""}));
        bob.permissions.remove(PvPCore.USE_PERMISSION);
        assertEquals(List.of(), server.core.pvpCommand().complete(bob, new String[]{""}));
    }

    @Test
    void consoleBareStatsShowsUsage() {
        server.core.pvpCommand().run(server.console(), new String[]{"stats"});
        assertEquals(List.of("Usage: /pvp stats <player>"), server.consoleOutput);
    }

    @Test
    void blankStatsLinesSuppressedInMenuAndChatAndHiddenSidebarIgnored() {
        server.set("stats.header", "", "stats.kills", "", "scoreboard.enabled", false);
        server.pvp(bob, "menu");
        assertTrue(bob.menu.items().get(StatusView.SLOT_STATS).lore().stream().noneMatch(String::isEmpty));
        bob.chat.clear();
        server.core.status().click(bob, StatusView.SLOT_SIDEBAR);
        assertTrue(bob.chat.isEmpty());
        server.pvp(bob, "stats bob");
        assertFalse(bob.readChat().startsWith("\n"));
    }

    @Test
    void readOnlyPeekDoesNotCreateEmptyRecords() {
        java.util.UUID unknown = java.util.UUID.randomUUID();
        assertNull(server.core.players().peek(unknown));
        assertFalse(server.core.players().all().containsKey(unknown));
    }

    @Test
    void corruptPlayerFieldsAreClampedOnLoad() throws IOException {
        Files.writeString(file, """
                players:
                  %s:
                    name: Clamped
                    cycle-progress-seconds: -50
                    processed-cycles: 9000000000
                    kills: 3000000000
                    deaths: 3000000000
                    streak: 3000000000
                    best-streak: 3000000000
                """.formatted(bob.id()));
        TestServer restarted = new TestServer(folder);
        PlayerData loaded = restarted.core.players().get(bob.id());
        assertEquals(0, loaded.getCycleProgressSeconds());
        assertEquals(Integer.MAX_VALUE, loaded.getProcessedCycles());
        assertEquals(Integer.MAX_VALUE, loaded.getKills());
        assertEquals(Integer.MAX_VALUE, loaded.getDeaths());
        assertEquals(Integer.MAX_VALUE, loaded.getStreak());
        assertEquals(Integer.MAX_VALUE, loaded.getBestStreak());
        // subsequent updates must keep restored counters saturated instead of wrapping to 0
        FakePlayer attacker = restarted.join("Attacker");
        FakePlayer victim = restarted.join("Victim");
        restarted.core.stats().onKill(bob.id(), "Clamped", victim);
        assertEquals(Integer.MAX_VALUE, loaded.getKills());
        assertEquals(Integer.MAX_VALUE, loaded.getStreak());
        assertEquals(Integer.MAX_VALUE, loaded.getBestStreak());
        restarted.core.stats().onKill(attacker, bob);
        assertEquals(Integer.MAX_VALUE, loaded.getDeaths());
    }
}
