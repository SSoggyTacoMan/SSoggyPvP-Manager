package org.SSoggy.SSoggyPvP.command;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;

class PvPCommandTest {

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
    void completionRejectsUnsupportedArgumentShapes() {
        assertEquals(List.of(), server.core.pvpCommand().complete(bob, new String[0]));
        assertEquals(List.of(), server.core.pvpCommand().complete(bob, new String[]{"on", ""}));
        assertEquals(List.of(), server.core.pvpCommand().complete(bob, new String[]{"stats", "Bob", ""}));
        assertEquals(List.of(), server.core.pvpCommand().complete(bob, new String[]{"bogus", ""}));
    }

    @Test
    void offlineStatsUseTheSavedCapitalization() {
        server.quit(bob);
        server.pvp(alice, "stats bOB");
        String chat = alice.readChat();
        assertTrue(chat.contains("PvP stats of Bob"), chat);
        assertTrue(chat.contains("Kills: 0"), chat);
    }

    @Test
    void emptyTopTemplatesSendNothing() {
        server.set("stats.top-header", "", "stats.top-line", "");
        server.core.onDeath(bob, alice);
        server.core.pvpCommand().run(server.console(), new String[]{"top"});
        assertEquals(List.of(), server.consoleOutput);
    }

    @Test
    void listSortsNamesAndConsoleSeesHiddenPlayers() {
        FakePlayer charlie = server.join("charlie");
        server.data(alice).setPvpEnabled(true);
        server.data(bob).setPvpEnabled(true);
        server.data(charlie).setPvpEnabled(true);
        alice.hiddenPlayers.add(bob);

        server.pvp(alice, "list");
        assertTrue(alice.readChat().contains("2 player(s): Alice, charlie"));

        server.core.pvpCommand().run(server.console(), new String[]{"list"});
        assertEquals(1, server.consoleOutput.size());
        assertTrue(server.consoleOutput.get(0).contains("3 player(s): Alice, Bob, charlie"));
    }

    @Test
    void topIsLimitedToTenPlayers() {
        for (int i = 0; i < 12; i++) {
            FakePlayer player = server.join("Player" + i);
            server.data(player).setKills(12 - i);
        }

        server.core.pvpCommand().run(server.console(), new String[]{"top"});

        assertEquals(11, server.consoleOutput.size()); // one header and ten entries
        assertTrue(server.consoleOutput.get(1).contains("1. Player0 - 12 kills, 0 deaths"));
        assertTrue(server.consoleOutput.get(10).contains("10. Player9 - 3 kills, 0 deaths"));
        assertTrue(server.consoleOutput.stream().noneMatch(line -> line.contains("Player10")));
    }

    @Test
    void consoleStatsRequiresANameAndUnknownNamesCreateNoRecord() {
        int before = server.core.players().all().size();

        server.core.pvpCommand().run(server.console(), new String[]{"stats"});
        server.core.pvpCommand().run(server.console(), new String[]{"stats", "Ghost"});

        assertEquals(2, server.consoleOutput.size());
        assertEquals("Usage: /pvp stats <player>", server.consoleOutput.get(0));
        assertTrue(server.consoleOutput.get(1).contains("'Ghost' has never joined"));
        assertEquals(before, server.core.players().all().size());
    }

    @Test
    void guiIsAnAliasForTheMenuCommand() {
        server.pvp(alice, "gui");

        assertNotNull(alice.menu);
        assertEquals(List.of("UI_BUTTON_CLICK"), alice.sounds);
    }
}
