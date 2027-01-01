package org.SSoggy.SSoggyPvP.manager;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;

class CombatManagerTest {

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

    private void bothOn() {
        server.data(alice).setPvpEnabled(true);
        server.data(bob).setPvpEnabled(true);
    }

    @Test
    void nullAndSelfHitsDoNotStartCombat() {
        server.core.combat().onHit(null, bob);
        server.core.combat().onHit(alice, alice);
        assertFalse(server.core.combat().isInCombat(alice));
        assertFalse(server.core.combat().isInCombat(bob));
        assertNull(server.core.combat().takeLoggedOutKiller(bob));
    }

    @Test
    void latestOpponentGetsCreditWhenVictimDiesWithoutAKiller() {
        FakePlayer charlie = server.join("Charlie");
        bothOn();
        server.data(charlie).setPvpEnabled(true);
        assertTrue(server.hit(alice, bob));
        assertTrue(server.hit(charlie, bob));

        server.core.onDeath(bob, null);

        assertEquals(0, server.data(alice).getKills());
        assertEquals(1, server.data(charlie).getKills());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("Charlie killed Bob")));
    }

    @Test
    void blockedAttackNoticeCanBeSentAgainAfterOneSecond() {
        assertFalse(server.hit(alice, bob));
        assertFalse(server.hit(alice, bob));
        assertEquals(1, alice.chat.size());

        server.now += 999;
        assertFalse(server.hit(alice, bob));
        assertEquals(1, alice.chat.size());

        server.now += 1;
        assertFalse(server.hit(alice, bob));
        assertEquals(2, alice.chat.size());
    }

    @Test
    void expiringTagOnlyMessagesOnlinePlayers() {
        bothOn();
        assertTrue(server.hit(alice, bob));
        server.quit(bob);
        alice.readChat();
        bob.readChat();

        server.seconds(11);

        assertTrue(alice.readChat().contains("You are no longer in combat."));
        assertTrue(bob.chat.isEmpty());
    }
}
