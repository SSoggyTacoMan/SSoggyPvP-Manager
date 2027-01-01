package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;

/** Kill, death and streak counting, repeat-kill protection, and the top list. */
class StatsManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer alice;
    private FakePlayer bob;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        alice = server.join("Alice");
        bob = server.join("Bob");
    }

    /** The default repeat window is 5 minutes; step past it so the same pair can count again. */
    private void pastRepeatWindow() {
        server.now += 5 * 60_000L + 1;
    }

    @Test
    void killCountsKillerStreakAndVictimDeath() {
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.data(alice).getKills());
        assertEquals(1, server.data(alice).getStreak());
        assertEquals(1, server.data(alice).getBestStreak());
        assertEquals(1, server.data(bob).getDeaths());
        assertEquals(0, server.data(bob).getStreak());
        assertEquals(0, server.data(bob).getKills());
    }

    @Test
    void dyingResetsTheStreakButKeepsTheBest() {
        server.core.stats().onKill(alice, bob);
        pastRepeatWindow();
        server.core.stats().onKill(alice, bob);
        assertEquals(2, server.data(alice).getStreak());
        assertEquals(2, server.data(alice).getBestStreak());

        server.core.stats().onKill(bob, alice);
        assertEquals(0, server.data(alice).getStreak());
        assertEquals(2, server.data(alice).getBestStreak());
        assertEquals(1, server.data(alice).getDeaths());
        assertEquals(1, server.data(bob).getKills());
    }

    @Test
    void killingTheSameVictimTooSoonDoesNotCount() {
        server.core.stats().onKill(alice, bob);
        server.core.stats().onKill(alice, bob); // farming: ignored
        assertEquals(1, server.data(alice).getKills());
        assertEquals(1, server.data(bob).getDeaths());

        server.now += 5 * 60_000L - 1; // still inside the window
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.data(alice).getKills());

        pastRepeatWindow();
        server.core.stats().onKill(alice, bob);
        assertEquals(2, server.data(alice).getKills());
        assertEquals(2, server.data(bob).getDeaths());
    }

    @Test
    void repeatWindowCanBeTurnedOff() {
        server.set("stats.same-victim-minutes", 0);
        server.core.stats().onKill(alice, bob);
        server.core.stats().onKill(alice, bob);
        assertEquals(2, server.data(alice).getKills());
    }

    @Test
    void streakIsBroadcastEveryNthKill() {
        server.set("kill-feed.streak-every", 2);
        server.core.stats().onKill(alice, bob);
        assertEquals(List.of(), server.broadcasts); // streak 1: nothing

        pastRepeatWindow();
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.broadcasts.size());
        assertTrue(server.broadcasts.get(0).contains("Alice is on a streak of 2"));

        pastRepeatWindow();
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.broadcasts.size()); // streak 3: nothing again
    }

    @Test
    void topSortsByKillsThenDeathsThenNameAndSkipsTheRest() {
        FakePlayer carol = server.join("Carol");
        FakePlayer dave = server.join("Dave");
        server.data(carol).setKills(9);
        server.data(alice).setKills(5);
        server.data(alice).setDeaths(3);
        server.data(bob).setKills(5);
        server.data(bob).setDeaths(1);
        server.data(dave).setKills(5);
        server.data(dave).setDeaths(1);
        server.data(carol).setDeaths(0);

        // a record without a name (never joined) never makes the list, and 0 kills never do
        PlayerData ghost = server.core.players().get(UUID.randomUUID());
        ghost.setKills(100);
        server.data(bob).setKills(5);
        PlayerData nobody = server.core.players().get(UUID.randomUUID());

        List<PlayerData> top = server.core.stats().top(10);
        assertEquals(List.of("Carol", "Bob", "Dave", "Alice"),
                top.stream().map(PlayerData::getName).toList());
        assertEquals(List.of("Carol", "Bob"), server.core.stats().top(2).stream()
                .map(PlayerData::getName).toList());
        assertEquals(List.of(), server.core.stats().top(0));
        assertTrue(nobody.getKills() == 0 && ghost.getName() == null);
    }

    @Test
    void countersSaturateAtMaxIntInsteadOfWrapping() {
        server.data(alice).setKills(Integer.MAX_VALUE);
        server.data(alice).setStreak(Integer.MAX_VALUE);
        server.data(bob).setDeaths(Integer.MAX_VALUE);
        server.core.stats().onKill(alice, bob);
        assertEquals(Integer.MAX_VALUE, server.data(alice).getKills());
        assertEquals(Integer.MAX_VALUE, server.data(alice).getStreak());
        assertEquals(Integer.MAX_VALUE, server.data(alice).getBestStreak());
        assertEquals(Integer.MAX_VALUE, server.data(bob).getDeaths());
    }

    @Test
    void aKillRequestsASave() throws IOException {
        server.core.stats().onKill(alice, bob);
        assertFalse(Files.exists(folder.toPath().resolve("playerdata.yml")));
        server.ticks(60); // the save is delayed
        String saved = Files.readString(folder.toPath().resolve("playerdata.yml"));
        assertTrue(saved.contains("kills: 1"), saved);
        assertTrue(saved.contains("deaths: 1"), saved);
    }
}
