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
}
