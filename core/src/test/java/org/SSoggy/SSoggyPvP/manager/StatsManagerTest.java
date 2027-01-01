package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;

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

    @Test
    void topSortsByKillsDeathsAndNameAndSkipsEmptyRecords() {
        FakePlayer charlie = server.join("Charlie");
        PlayerData aliceData = server.data(alice);
        PlayerData bobData = server.data(bob);
        PlayerData charlieData = server.data(charlie);
        aliceData.setKills(5);
        aliceData.setDeaths(2);
        bobData.setKills(5);
        bobData.setDeaths(1);
        charlieData.setKills(5);
        charlieData.setDeaths(1);

        PlayerData unnamed = server.core.players().get(UUID.randomUUID());
        unnamed.setKills(99);
        server.join("Nobody");

        assertEquals(List.of("Bob", "Charlie", "Alice"), server.core.stats().top(3).stream()
                .map(PlayerData::getName).toList());
        assertEquals(List.of("Bob", "Charlie"), server.core.stats().top(2).stream()
                .map(PlayerData::getName).toList());
    }

    @Test
    void sameVictimWindowAllowsAnotherKillAtTheExactBoundary() {
        server.set("stats.same-victim-minutes", 1);
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.data(alice).getKills());

        server.now += 60_000;
        server.core.stats().onKill(alice, bob);
        assertEquals(2, server.data(alice).getKills());

        server.now += 59_000;
        server.core.stats().onKill(alice, bob);
        assertEquals(2, server.data(alice).getKills());
    }

    @Test
    void streakBroadcastCanBeDisabled() {
        server.set("kill-feed.streak-every", 0);
        server.core.stats().onKill(alice, bob);
        assertEquals(1, server.data(alice).getStreak());
        assertTrue(server.broadcasts.isEmpty());
    }
}
