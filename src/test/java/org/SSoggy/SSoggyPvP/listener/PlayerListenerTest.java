package org.SSoggy.SSoggyPvP.listener;

import java.io.File;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PlayerListenerTest {

    @TempDir
    File folder;
    private TestServer server;
    private PlayerListener listener;
    private Player player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        listener = new PlayerListener(server.plugin);
        player = server.join("Steve");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void remindsOnlyPlayersInDebt() {
        listener.onPlayerJoin(new PlayerJoinEvent(player, ""));
        verify(server.scheduler, never()).runTaskLater(any(), any(Runnable.class), anyLong());

        server.data(player).setPvpDebtSeconds(100);
        listener.onPlayerJoin(new PlayerJoinEvent(player, ""));
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(server.scheduler).runTaskLater(eq(server.plugin), task.capture(), eq(40L));

        server.data(player).setPvpDebtSeconds(95);
        task.getValue().run();
        verify(player).sendMessage(contains("1m 35s"));

        server.data(player).setPvpDebtSeconds(0);
        task.getValue().run();
        verify(player, times(1)).sendMessage(anyString());
    }

    @Test
    void quittingSavesAndDropsRuntimeState() {
        server.zones.setPosition(player.getUniqueId(), 0, new Location(server.world, 0, 0, 0));
        listener.onPlayerQuit(new PlayerQuitEvent(player, ""));
        verify(server.scheduler).runTaskLaterAsynchronously(eq(server.plugin), any(Runnable.class), anyLong());
        verify(server.scoreboards).handleQuit(player.getUniqueId());
        assertNull(server.zones.getSelection(player.getUniqueId()));
    }
}
