package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.Text;

import static org.junit.jupiter.api.Assertions.*;

/** The status lines, the stats lines, the reason words, and the /pvp menu. */
class StatusViewTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer bob;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        bob = server.join("Bob");
    }

    /** The status lines without color codes, the way chat and the sidebar show them. */
    private List<String> lines(FakePlayer player) {
        return server.core.status().lines(player).stream().map(Text::stripColor).toList();
    }

    private List<String> stats(PlayerData data) {
        return server.core.status().stats(data).stream().map(Text::stripColor).toList();
    }

    private String name(Menu menu, int slot) {
        return Text.stripColor(menu.items().get(slot).name());
    }

    private List<String> lore(Menu menu, int slot) {
        return menu.items().get(slot).lore().stream().map(Text::stripColor).toList();
    }

    @Test
    void linesShowTheToggleTheNextForcedPvPAndTheStats() {
        assertEquals(List.of("PvP: off", "Next forced PvP: 1h 0s", "Kills: 0 (streak 0)", "Playtime: 0s"),
                lines(bob));
        server.data(bob).setPvpEnabled(true);
        assertEquals("PvP: on", lines(bob).get(0));
    }

    @Test
    void debtReplacesTheNextForcedLineWithTheTimeLeft() {
        server.data(bob).setPvpDebtSeconds(60);
        assertEquals(List.of("PvP: on", "Forced by: playtime debt", "Your toggle: off", "Time left: 1m 0s",
                "Kills: 0 (streak 0)", "Playtime: 0s"), lines(bob));
    }

    @Test
    void combatAddsALineWhileTagged() {
        server.core.combat().onHit(server.join("Alice"), bob);
        assertTrue(lines(bob).contains("In combat: 10s"), lines(bob).toString());
    }

    @Test
    void emptyConfigLinesAreLeftOut() {
        server.set("status.kills", "", "status.playtime", "");
        assertEquals(List.of("PvP: off", "Next forced PvP: 1h 0s"), lines(bob));
    }

    @Test
    void debtLineNeedsThePlaytimeSystemToApply() {
        server.set("playtime.enabled", false);
        server.data(bob).setPvpDebtSeconds(60);
        List<String> lines = lines(bob);
        assertFalse(lines.stream().anyMatch(line -> line.startsWith("Time left")), lines.toString());
        assertFalse(lines.stream().anyMatch(line -> line.startsWith("Forced by")), lines.toString());
    }

    @Test
    void statsLinesFormatTheRatioWithTwoDecimals() {
        server.data(bob).setKills(3);
        server.data(bob).setDeaths(2);
        server.data(bob).setStreak(1);
        server.data(bob).setBestStreak(2);
        assertEquals(List.of("Kills: 3", "Deaths: 2", "Kills per death: 1.50", "Streak: 1 (best 2)"),
                stats(server.data(bob)));

        server.data(bob).setKills(0);
        server.data(bob).setDeaths(0);
        assertEquals("Kills per death: 0.00", stats(server.data(bob)).get(2));
    }

    @Test
    void reasonIsEmptyForTheOwnToggleAndAWordOtherwise() {
        assertEquals("", server.core.status().reason(PvPState.toggle(true)));
        assertEquals("a PvP event", server.core.status().reason(PvPState.forced(PvPState.Reason.EVENT)));
        assertEquals("playtime debt", server.core.status().reason(PvPState.forced(PvPState.Reason.DEBT)));
    }

    @Test
    void menuShowsEverySlotWithTheRightContent() {
        Menu menu = server.core.status().menu(bob);
        assertEquals("SSoggyPvP", Text.stripColor(menu.title()));
        assertEquals(Menu.Icon.OFF, menu.items().get(StatusView.SLOT_TOGGLE).icon());
        assertEquals("PvP: off", name(menu, StatusView.SLOT_TOGGLE));
        assertEquals(List.of("Click to switch"), lore(menu, StatusView.SLOT_TOGGLE));
        assertEquals(Menu.Icon.STATUS, menu.items().get(StatusView.SLOT_STATUS).icon());
        assertEquals(lines(bob), lore(menu, StatusView.SLOT_STATUS));
        assertEquals("Not in a zone", name(menu, StatusView.SLOT_ZONE));
        assertEquals(List.of(), lore(menu, StatusView.SLOT_ZONE));
        assertEquals(Menu.Icon.STATS, menu.items().get(StatusView.SLOT_STATS).icon());
        assertEquals(stats(server.data(bob)), lore(menu, StatusView.SLOT_STATS));
        assertEquals("Sidebar: on", name(menu, StatusView.SLOT_SIDEBAR));
        assertEquals("Close", name(menu, StatusView.SLOT_CLOSE));
    }

    @Test
    void menuShowsTheZoneThePlayerIsIn() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(bob);
        Menu menu = server.core.status().menu(bob);
        assertEquals("PvP zone", name(menu, StatusView.SLOT_ZONE));
        assertEquals(List.of("You are inside arena"), lore(menu, StatusView.SLOT_ZONE));
        assertEquals(List.of("Forced on by a PvP zone"), lore(menu, StatusView.SLOT_TOGGLE));

        server.zone("arena", PvPZone.Type.SAFE);
        menu = server.core.status().menu(bob);
        assertEquals("Safe zone", name(menu, StatusView.SLOT_ZONE));
        assertEquals(List.of("Forced off by a safe zone"), lore(menu, StatusView.SLOT_TOGGLE));
    }

    @Test
    void combatWithTheToggleOffOffersTheToggleHint() {
        server.core.combat().onHit(server.join("Alice"), bob);
        assertEquals(List.of("Click to switch"), lore(server.core.status().menu(bob), StatusView.SLOT_TOGGLE));
    }

    @Test
    void combatWithTheToggleOnShowsTheForcedHint() {
        server.data(bob).setPvpEnabled(true);
        server.core.combat().onHit(server.join("Alice"), bob);
        assertEquals(List.of("Forced on by combat"), lore(server.core.status().menu(bob), StatusView.SLOT_TOGGLE));
    }

    @Test
    void respawnProtectionStillOffersTheToggleHint() {
        server.set("respawn-protection-seconds", 60);
        server.data(bob).setPvpEnabled(true);
        server.core.rules().protectAfterRespawn(bob.id());
        server.core.rules().onRespawn(bob);
        assertEquals(PvPState.Reason.PROTECTED, server.core.rules().stateOf(bob).reason());
        assertEquals(List.of("Click to switch"), lore(server.core.status().menu(bob), StatusView.SLOT_TOGGLE));
    }

    @Test
    void menuHidesTheSidebarSlotWhenTheScoreboardIsOff() {
        server.set("scoreboard.enabled", false);
        assertFalse(server.core.status().menu(bob).items().containsKey(StatusView.SLOT_SIDEBAR));
    }

    @Test
    void debtWithTheToggleOffDoesNotClaimToBeForcedOn() {
        server.data(bob).setPvpDebtSeconds(60); // toggle is off, so the menu offers the click, not "forced on"
        assertEquals(List.of("Click to switch"), lore(server.core.status().menu(bob), StatusView.SLOT_TOGGLE));

        server.data(bob).setPvpEnabled(true);
        assertEquals(List.of("Forced on by playtime debt"),
                lore(server.core.status().menu(bob), StatusView.SLOT_TOGGLE));
    }

    @Test
    void clickToggleSwitchesPvPAndRefreshesTheMenu() {
        server.pvp(bob, "menu");
        server.core.status().click(bob, StatusView.SLOT_TOGGLE);
        assertTrue(server.data(bob).isPvpEnabled());
        assertTrue(bob.sounds.contains("UI_BUTTON_CLICK"));
        assertNotNull(bob.menu); // reopened with the new state
        assertEquals(Menu.Icon.ON, bob.menu.items().get(StatusView.SLOT_TOGGLE).icon());
    }

    @Test
    void clickCloseClosesTheMenuOnTheNextTickOnly() {
        server.pvp(bob, "menu");
        server.core.status().click(bob, StatusView.SLOT_CLOSE);
        assertNotNull(bob.menu); // an inventory must not close inside its own click event
        server.ticks(1);
        assertNull(bob.menu);
    }

    @Test
    void clickSidebarTogglesTheScoreboard() {
        server.core.status().click(bob, StatusView.SLOT_SIDEBAR);
        assertFalse(server.data(bob).isScoreboardEnabled());
        assertTrue(bob.readChat().contains("Sidebar off."));
        assertNull(bob.sidebar);

        server.core.status().click(bob, StatusView.SLOT_SIDEBAR);
        assertTrue(server.data(bob).isScoreboardEnabled());
        assertTrue(bob.readChat().contains("Sidebar on."));
    }

    @Test
    void sidebarCanBeRefusedByConfig() {
        server.set("scoreboard.enabled", false);
        server.core.status().toggleSidebar(bob);
        assertTrue(bob.readChat().contains("disabled on this server"));
        assertTrue(server.data(bob).isScoreboardEnabled());

        // the menu slot is a no-op too, without reopening the menu
        server.pvp(bob, "menu");
        server.core.status().click(bob, StatusView.SLOT_SIDEBAR);
        assertTrue(server.data(bob).isScoreboardEnabled());
        assertNotNull(bob.menu); // untouched by the click
    }

    @Test
    void clicksDoNothingWhenTheGuiIsDisabled() {
        server.pvp(bob, "menu");
        assertNotNull(bob.menu);
        server.set("gui.enabled", false);
        server.core.status().click(bob, StatusView.SLOT_TOGGLE);
        assertFalse(server.data(bob).isPvpEnabled());
        assertTrue(bob.readChat().contains("menu is disabled"));
        server.ticks(1);
        assertNull(bob.menu);
    }

    @Test
    void unknownSlotsAreIgnored() {
        server.pvp(bob, "menu");
        bob.sounds.clear();
        bob.chat.clear();
        server.core.status().click(bob, 40); // the player's own inventory
        assertNotNull(bob.menu);
        assertEquals(List.of(), bob.sounds);
        assertEquals("", bob.readChat());
    }

    @Test
    void sidebarShowsTheSameLinesAsTheStatus() {
        server.data(bob).setPvpDebtSeconds(60);
        server.set("playtime.min-players", 9); // alone, so the debt does not count down while ticking
        server.seconds(1);
        assertEquals(lines(bob), bob.sidebar);
    }
}
