package org.SSoggy.SSoggyPvP.manager;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer.Bar;

import static org.junit.jupiter.api.Assertions.*;

class EventManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Player");
    }

    @Test
    void disabledBossbarStaysHiddenForStartJoinAndTick() {
        server.set("event-bossbar.enabled", false);
        server.core.event().start(EventManager.Mode.PVP, 0);
        assertFalse(player.bars.containsKey(Bar.EVENT));

        FakePlayer late = server.join("Late");
        assertFalse(late.bars.containsKey(Bar.EVENT));

        server.seconds(1);
        assertFalse(player.bars.containsKey(Bar.EVENT));
        assertFalse(late.bars.containsKey(Bar.EVENT));
    }

    @Test
    void indefiniteTruceHasFullBarAndStopsCleanly() {
        server.core.event().start(EventManager.Mode.TRUCE, 0);
        FakePlayer.ShownBar bar = player.bars.get(Bar.EVENT);
        assertNotNull(bar);
        assertEquals("Truce", bar.title());
        assertEquals(1f, bar.progress(), 0.0001f);

        server.seconds(1);
        assertEquals(EventManager.Mode.TRUCE, server.core.event().mode());
        assertTrue(server.core.event().stop());
        assertFalse(player.bars.containsKey(Bar.EVENT));
        assertFalse(server.core.event().stop());
    }
}
