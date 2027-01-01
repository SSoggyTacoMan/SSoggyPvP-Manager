package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PvPState.Reason;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.util.Text;

import static org.junit.jupiter.api.Assertions.*;

class StatusViewTest {

    @TempDir
    File folder;
    private TestServer server;
    private FakePlayer player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        player = server.join("Player");
    }

    private String toggleHint() {
        return Text.stripColor(server.core.status().menu(player).items()
                .get(StatusView.SLOT_TOGGLE).lore().get(0));
    }

    @Test
    void statusLinesIncludeCombatTime() {
        FakePlayer opponent = server.join("Opponent");
        server.data(player).setPvpEnabled(true);
        server.data(opponent).setPvpEnabled(true);
        assertTrue(server.hit(player, opponent));

        List<String> lines = server.core.status().lines(player);
        assertTrue(lines.stream().map(Text::stripColor).anyMatch(line -> line.contains("In combat: 10s")),
                lines.toString());
    }

    @Test
    void menuHintFollowsZonesAndRespawnProtection() {
        assertEquals("Click to switch", toggleHint());

        server.zone("spawn", PvPZone.Type.SAFE);
        TestServer.enterZone(player);
        assertEquals("Forced off by a safe zone", toggleHint());

        server.zone("spawn", PvPZone.Type.PVP);
        assertEquals("Forced on by a PvP zone", toggleHint());

        player.moveTo(0, 64, 0);
        FakePlayer opponent = server.join("Opponent");
        server.core.onDeath(player, opponent);
        server.core.onRespawn(player);
        assertEquals(Reason.PROTECTED, server.state(player).reason());
        assertEquals("Click to switch", toggleHint());
    }

    @Test
    void combatMenuHintDependsOnThePlayersToggle() {
        FakePlayer opponent = server.join("Opponent");
        server.data(player).setPvpEnabled(true);
        server.data(opponent).setPvpEnabled(true);
        assertTrue(server.hit(player, opponent));
        assertEquals("Forced on by combat", toggleHint());

        server.data(player).setPvpEnabled(false);
        assertEquals("Click to switch", toggleHint());
    }

    @Test
    void debtMenuHintDependsOnThePlayersToggle() {
        server.data(player).setPvpDebtSeconds(60);
        assertEquals("Click to switch", toggleHint());

        server.data(player).setPvpEnabled(true);
        assertEquals("Forced on by playtime debt", toggleHint());
    }

    @Test
    void disabledMenuClickClosesOnTheNextTick() {
        server.set("gui.enabled", false);
        player.openMenu(server.core.status().menu(player));
        server.core.status().click(player, StatusView.SLOT_TOGGLE);

        assertNotNull(player.menu);
        assertFalse(server.data(player).isPvpEnabled());
        server.ticks(1);
        assertNull(player.menu);
        assertTrue(player.readChat().contains("menu is disabled"));
    }
}
