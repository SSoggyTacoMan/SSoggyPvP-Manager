package org.SSoggy.SSoggyPvP.manager;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PlayerData;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStoreTest {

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
    void defaultsFollowConfigWithoutAddingAPlayer() {
        server.set("default-pvp-state", true, "scoreboard.default-on", false);
        int before = server.core.players().all().size();

        PlayerData data = server.core.players().defaults();

        assertTrue(data.isPvpEnabled());
        assertFalse(data.isScoreboardEnabled());
        assertNull(data.getName());
        assertEquals(before, server.core.players().all().size());
    }

    @Test
    void resetKeepsNameAndRestoresConfiguredDefaults() {
        server.set("default-pvp-state", true, "scoreboard.default-on", false);
        PlayerData data = server.data(player);
        data.setPvpEnabled(false);
        data.setScoreboardEnabled(true);
        data.setKills(7);
        data.setDeaths(3);
        data.setPvpDebtSeconds(90);

        server.core.players().reset(player.id());
        PlayerData reset = server.data(player);

        assertEquals("Player", reset.getName());
        assertTrue(reset.isPvpEnabled());
        assertFalse(reset.isScoreboardEnabled());
        assertEquals(0, reset.getKills());
        assertEquals(0, reset.getDeaths());
        assertEquals(0, reset.getPvpDebtSeconds());
    }
}
