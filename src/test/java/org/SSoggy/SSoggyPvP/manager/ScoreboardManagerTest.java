package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScoreboardManagerTest {

    @TempDir
    File folder;
    private TestServer server;
    private ScoreboardManager manager;
    private Player player;
    private final Scoreboard main = mock(Scoreboard.class);
    private final Scoreboard ours = mock(Scoreboard.class);
    private final Objective objective = mock(Objective.class);

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        org.bukkit.scoreboard.ScoreboardManager bukkitManager = mock(org.bukkit.scoreboard.ScoreboardManager.class);
        when(bukkitManager.getMainScoreboard()).thenReturn(main);
        when(bukkitManager.getNewScoreboard()).thenReturn(ours);
        server.bukkit.when(Bukkit::getScoreboardManager).thenReturn(bukkitManager);
        when(ours.registerNewObjective(anyString(), nullable(Criteria.class), anyString())).thenReturn(objective);
        when(ours.getObjective(anyString())).thenReturn(objective);
        when(ours.getEntries()).thenReturn(Set.of());
        when(objective.getScore(anyString())).thenReturn(mock(Score.class));

        manager = new ScoreboardManager(server.plugin);
        player = server.join("Steve");
        shows(main);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void shows(Scoreboard board) {
        when(player.getScoreboard()).thenReturn(board);
    }

    @Test
    void replacesTheMainBoardOnceAndClearsStaleLines() {
        manager.updatePlayer(player);
        shows(ours);
        when(ours.getEntries()).thenReturn(Set.of("§7PvP: §coff", "old line"));
        manager.updatePlayer(player);

        verify(player, times(1)).setScoreboard(ours);
        verify(ours).resetScores("old line");
        verify(ours, never()).resetScores("§7PvP: §coff");
    }

    @Test
    void leavesAnotherPluginsBoardAlone() {
        Scoreboard foreign = mock(Scoreboard.class);
        manager.updatePlayer(player);
        shows(foreign);

        manager.updatePlayer(player);
        server.data(player).setScoreboardEnabled(false);
        manager.updatePlayer(player);
        manager.stop();

        verify(player, never()).setScoreboard(main);
        verifyNoInteractions(foreign);
    }

    @Test
    void hidesWhenThePlayerOrTheServerTurnsItOff() {
        manager.updatePlayer(player);
        shows(ours);
        server.config.set("scoreboard.enabled", false);
        manager.loadConfigValues();
        manager.updatePlayer(player);
        verify(player).setScoreboard(main);
    }

    @Test
    void stopRestoresTheMainBoard() {
        manager.updatePlayer(player);
        shows(ours);
        manager.stop();
        verify(player).setScoreboard(main);
        verify(objective, atLeast(List.of("PvP", "Next", "Playtime").size())).getScore(anyString());
    }
}
