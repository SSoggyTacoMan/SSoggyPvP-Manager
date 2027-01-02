package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;

/** Server-wide PvP events and truces: announcements, the boss bar countdown, and stopping. */
class EventManagerTest {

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
    void startBroadcastsTitlesSoundsAndShowsTheBar() {
        server.core.event().start(EventManager.Mode.PVP, 30);
        assertEquals(EventManager.Mode.PVP, server.core.event().mode());
        assertEquals(1, server.broadcasts.size());
        assertTrue(server.broadcasts.get(0).contains("PvP event started."));
        assertTrue(server.broadcasts.get(0).contains("for 30s"));
        assertEquals("PvP event|Everyone can be attacked", alice.titles.get(0));
        assertTrue(alice.sounds.contains("ENTITY_WITHER_SPAWN"));

        FakePlayer.ShownBar bar = alice.bars.get(Bar.EVENT);
        assertEquals("PvP event 30s", bar.title());
        assertEquals(BarColor.PURPLE, bar.color());
        assertEquals(1f, bar.progress(), 0.001f);
    }

    @Test
    void theBarCountsDownAndTheEventEndsAtZero() {
        server.core.event().start(EventManager.Mode.PVP, 30);
        server.seconds(15);
        assertEquals("PvP event 15s", alice.bars.get(Bar.EVENT).title());
        assertEquals(0.5f, alice.bars.get(Bar.EVENT).progress(), 0.04f);

        server.seconds(15);
        assertEquals(EventManager.Mode.NONE, server.core.event().mode());
        assertFalse(alice.bars.containsKey(Bar.EVENT));
        assertFalse(bob.bars.containsKey(Bar.EVENT));
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("PvP event is over")));
    }

    @Test
    void zeroSecondsMeansUntilStopped() {
        server.core.event().start(EventManager.Mode.PVP, 0);
        assertTrue(server.broadcasts.get(0).contains("until it is stopped"));
        // no end time: the trailing space and color code are stripped from the bar title
        assertEquals("PvP event", alice.bars.get(Bar.EVENT).title());
        assertEquals(1f, alice.bars.get(Bar.EVENT).progress(), 0.001f);

        server.seconds(120); // it does not end on its own
        assertEquals(EventManager.Mode.PVP, server.core.event().mode());
        assertEquals(1f, alice.bars.get(Bar.EVENT).progress(), 0.001f);
    }

    @Test
    void stopWithoutAnEventDoesNothing() {
        assertFalse(server.core.event().stop());
        assertEquals(List.of(), server.broadcasts);
        assertFalse(alice.bars.containsKey(Bar.EVENT));
    }

    @Test
    void aTruceProtectsEveryoneAndHasItsOwnLook() {
        server.core.event().start(EventManager.Mode.TRUCE, 0);
        assertEquals(EventManager.Mode.TRUCE, server.core.event().mode());
        assertTrue(server.broadcasts.get(0).contains("Truce started."));
        assertEquals("Truce", alice.bars.get(Bar.EVENT).title());
        assertEquals(BarColor.GREEN, alice.bars.get(Bar.EVENT).color());
        assertEquals(PvPState.Reason.TRUCE, server.state(alice).reason());
        assertEquals(PvPState.Reason.TRUCE, server.state(bob).reason());

        assertTrue(server.core.event().stop());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("truce is over")));
        assertFalse(alice.bars.containsKey(Bar.EVENT));
        assertNotEquals(PvPState.Reason.TRUCE, server.state(alice).reason());
    }

    @Test
    void lateJoinersGetTheBarOfTheRunningEvent() {
        server.core.event().start(EventManager.Mode.PVP, 60);
        FakePlayer carol = server.join("Carol"); // core.onJoin tells the event manager
        assertTrue(carol.bars.containsKey(Bar.EVENT));
        assertEquals("PvP event 1m 0s", carol.bars.get(Bar.EVENT).title());
    }

    @Test
    void theBarCanBeDisabledButTheAnnouncementsStay() {
        server.set("event-bossbar.enabled", false);
        server.core.event().start(EventManager.Mode.PVP, 30);
        assertFalse(alice.bars.containsKey(Bar.EVENT));
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("PvP event started.")));
        server.seconds(2);
        assertFalse(alice.bars.containsKey(Bar.EVENT));
    }

    @Test
    void aNewEventReplacesTheRunningOne() {
        server.core.event().start(EventManager.Mode.PVP, 30);
        server.core.event().start(EventManager.Mode.TRUCE, 0);
        assertEquals(EventManager.Mode.TRUCE, server.core.event().mode());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("Truce started.")));
        assertTrue(server.core.event().stop());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("truce is over")));
        assertEquals(EventManager.Mode.NONE, server.core.event().mode());
    }

    @Test
    void eventsDoNotSurviveARestart() {
        server.core.event().start(EventManager.Mode.PVP, 30);
        server.core.stop();
        assertEquals(EventManager.Mode.NONE, new TestServer(folder).core.event().mode());
    }
}
