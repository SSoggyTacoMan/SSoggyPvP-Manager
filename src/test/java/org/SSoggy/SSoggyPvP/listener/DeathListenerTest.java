package org.SSoggy.SSoggyPvP.listener;

import java.io.File;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DeathListenerTest {

    @TempDir
    File folder;
    private TestServer server;
    private Player victim;
    private Player killer;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        victim = server.join("Victim");
        killer = server.join("Killer");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void die() {
        PlayerDeathEvent event = mock(PlayerDeathEvent.class);
        when(event.getEntity()).thenReturn(victim);
        new DeathListener(server.plugin).onPlayerDeath(event);
    }

    private void verifyBroadcasts(int count) {
        server.bukkit.verify(() -> Bukkit.broadcastMessage(anyString()), times(count));
    }

    @Test
    void killIsAnnouncedAndReducesDebt() {
        when(victim.getKiller()).thenReturn(killer);
        server.config.set("playtime.kill-reduces-debt-seconds", 10);
        server.playtime.loadConfigValues();
        server.data(killer).setPvpDebtSeconds(30);

        die();

        server.bukkit.verify(() -> Bukkit.broadcastMessage(
                "§c⚔ §fKiller §7killed §fVictim §7at §f0, 64, 0 §7in §fworld"));
        verifyBroadcasts(1);
        assertEquals(20, server.data(killer).getPvpDebtSeconds());
    }

    @Test
    void forcedDeathIsAnnouncedWithItsReason() {
        server.data(victim).setPvpDebtSeconds(30);
        die();
        server.bukkit.verify(() -> Bukkit.broadcastMessage(contains("forced on by playtime debt")));
        verifyBroadcasts(1);
    }

    @Test
    void ordinaryDeathsAndDisabledFeedsAreQuiet() {
        die();
        when(victim.getKiller()).thenReturn(victim);
        die();
        when(victim.getKiller()).thenReturn(killer);
        server.data(victim).setPvpDebtSeconds(30);
        server.config.set("kill-feed.enabled", false);
        server.config.set("kill-feed.forced-deaths", false);
        die();
        verifyBroadcasts(0);
    }
}
