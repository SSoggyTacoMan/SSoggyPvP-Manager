package org.SSoggy.SSoggyPvP.manager;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.FakePlayer;
import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.TestServer;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;

/** The combat tag: who fought whom, what it blocks, and what happens on logout. */
class CombatManagerTest {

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

    private void bothOn() {
        server.data(alice).setPvpEnabled(true);
        server.data(bob).setPvpEnabled(true);
    }

    @Test
    void hitTagsBothPlayersAndTheTagCountsDown() {
        server.core.combat().onHit(alice, bob);
        assertTrue(server.core.combat().isInCombat(alice));
        assertTrue(server.core.combat().isInCombat(bob));
        assertEquals(10, server.core.combat().secondsLeft(alice));
        assertEquals(10, server.core.combat().secondsLeft(bob));
        assertTrue(alice.readChat().contains("You are in combat"));
        assertTrue(bob.readChat().contains("You are in combat"));

        server.now += 9_500;
        assertEquals(1, server.core.combat().secondsLeft(bob)); // rounds up
        server.now += 500;
        assertEquals(0, server.core.combat().secondsLeft(bob));
        assertFalse(server.core.combat().isInCombat(bob));
    }

    @Test
    void anotherHitRestartsTheTag() {
        server.core.combat().onHit(alice, bob);
        server.now += 5_000;
        server.core.combat().onHit(bob, alice);
        assertEquals(10, server.core.combat().secondsLeft(alice));
        assertEquals(10, server.core.combat().secondsLeft(bob));
    }

    @Test
    void clearRemovesOnlyThatPlayer() {
        server.core.combat().onHit(alice, bob);
        server.core.combat().clear(alice.id());
        assertFalse(server.core.combat().isInCombat(alice));
        assertTrue(server.core.combat().isInCombat(bob));
    }

    @Test
    void expiredTagsAreRemovedAndAnnouncedOnTick() {
        server.core.combat().onHit(alice, bob);
        server.now += 10_000;
        server.ticks(20); // one second, combat.tick runs
        assertFalse(server.core.combat().isInCombat(bob));
        assertTrue(bob.readChat().contains("no longer in combat"));
        // already gone: no second announcement on the next tick
        server.ticks(20);
        assertFalse(bob.readChat().contains("no longer in combat"));
    }

    @Test
    void selfAndNullAttackersAreNeverBlockedNorTagged() {
        assertFalse(server.core.combat().blocksAttack(null, bob));
        assertFalse(server.core.combat().blocksAttack(alice, alice));
        server.core.combat().onHit(alice, alice);
        assertFalse(server.core.combat().isInCombat(alice));
        assertEquals("", alice.readChat());
    }

    @Test
    void bothOnMeansTheAttackGoesThrough() {
        bothOn();
        assertFalse(server.core.combat().blocksAttack(alice, bob));
        assertEquals("", alice.readChat());
    }

    @Test
    void blockedAttackExplainsEachSide() {
        // attacker's own PvP is off
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertTrue(alice.readChat().contains("Your PvP is off"));

        // attacker is forced off by a safe zone (a second passed, so the notice is not throttled)
        bothOn();
        server.zone("spawn", PvPZone.Type.SAFE);
        TestServer.enterZone(alice);
        server.now += 1_000;
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        String chat = alice.readChat();
        assertTrue(chat.contains("forced off by a safe zone"), chat);
        assertFalse(chat.contains("/pvp on"), chat); // would not help here

        // victim's own PvP is off
        alice.moveTo(0, 64, 0);
        server.data(bob).setPvpEnabled(false);
        server.now += 1_000;
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertTrue(alice.readChat().contains("has PvP turned off"));

        // victim is forced off (safe zone), so the attack is "protected"
        TestServer.enterZone(bob);
        server.now += 1_000;
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertTrue(alice.readChat().contains("protected by a safe zone"));
    }

    @Test
    void blockedNoticesAreThrottledToOnePerSecond() {
        for (int i = 0; i < 5; i++) assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertEquals(1, alice.chat.size());
        server.now += 999;
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertEquals(1, alice.chat.size());
        server.now += 1;
        assertTrue(server.core.combat().blocksAttack(alice, bob));
        assertEquals(2, alice.chat.size());
    }

    @Test
    void turningTheTagOffOnReloadFreesEveryone() {
        server.core.combat().onHit(alice, bob);
        assertTrue(server.core.combat().isInCombat(bob));
        server.set("combat-tag.seconds", 0);
        assertFalse(server.core.combat().isInCombat(bob));
        server.core.combat().onHit(alice, bob);
        assertFalse(server.core.combat().isInCombat(bob));
    }

    @Test
    void tagSecondsAcceptOneYearAndFallBackBeyondIt() {
        server.set("combat-tag.seconds", 86_400L * 365); // the max is allowed
        server.core.combat().onHit(alice, bob);
        assertEquals(86_400L * 365, server.core.combat().secondsLeft(bob));

        server.set("combat-tag.seconds", 86_400L * 365 + 1); // beyond it: the default, with a warning
        server.core.combat().clear(bob.id());
        server.core.combat().onHit(alice, bob);
        assertEquals(10, server.core.combat().secondsLeft(bob));
        assertTrue(server.log.stream().anyMatch(line -> line.contains("combat-tag.seconds")), server.log::toString);
    }

    @Test
    void tagsSurviveALogoutAndTheLoggedOutOpponentStillGetsCredit() {
        server.core.combat().onHit(alice, bob);
        server.quit(alice); // kill-on-logout is off by default
        assertTrue(server.core.combat().isInCombat(bob));

        CombatManager.Killer killer = server.core.combat().takeLoggedOutKiller(bob);
        assertNotNull(killer);
        assertEquals(alice.id(), killer.id());
        assertEquals("Alice", killer.name());

        server.core.combat().clear(bob.id());
        assertNull(server.core.combat().takeLoggedOutKiller(bob));
    }

    @Test
    void deathWithoutAKillerCreditsOnlyTheLastOpponent() {
        FakePlayer charlie = server.join("Charlie");
        server.core.combat().onHit(alice, bob);
        server.core.combat().onHit(charlie, bob);

        server.core.onDeath(bob, null);

        assertEquals(0, server.data(alice).getKills());
        assertEquals(1, server.data(charlie).getKills());
        assertEquals(1, server.data(bob).getDeaths());
    }

    @Test
    void killOnLogoutKillsTheLeaverAndClearsTheTag() {
        server.set("combat-tag.kill-on-logout", true);
        server.core.combat().onHit(alice, bob);
        boolean[] killed = {false};
        bob.onKill = () -> killed[0] = true;
        server.quit(bob);
        assertTrue(killed[0]);
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("Bob left during combat")));
        assertFalse(server.core.combat().isInCombat(bob));
    }

    @Test
    void killOnLogoutLeavesPlayersWhoAreNotInCombatAlone() {
        server.set("combat-tag.kill-on-logout", true);
        boolean[] killed = {false};
        bob.onKill = () -> killed[0] = true;
        server.quit(bob);
        assertFalse(killed[0]);
        assertEquals(List.of(), server.broadcasts);
    }

    @Test
    void blockedCommandsMatchNamesAndNamespacesButNotAdmins() {
        server.set("combat-tag.blocked-commands", List.of("spawn", "/Home"));
        server.core.combat().onHit(alice, bob);

        assertFalse(server.core.combat().blocksCommand(bob, "/msg Alice hi")); // not tagged command
        assertTrue(server.core.combat().blocksCommand(bob, "/spawn"));
        assertTrue(bob.readChat().contains("can't use that command for another 10s"));
        assertTrue(server.core.combat().blocksCommand(bob, "home")); // no slash works too
        assertTrue(server.core.combat().blocksCommand(bob, "/essentials:HOME base")); // namespace is stripped
        assertFalse(server.core.combat().blocksCommand(bob, "/homealone"));

        bob.permissions.add(PvPCore.ADMIN_PERMISSION);
        assertFalse(server.core.combat().blocksCommand(bob, "/spawn"));

        bob.permissions.remove(PvPCore.ADMIN_PERMISSION);
        server.core.combat().clear(bob.id());
        assertFalse(server.core.combat().blocksCommand(bob, "/spawn")); // no longer in combat
    }

    @Test
    void emptyBlockListBlocksNothing() {
        server.set("combat-tag.blocked-commands", List.of());
        server.core.combat().onHit(alice, bob);
        bob.readChat(); // ignore the combat-start message
        assertFalse(server.core.combat().blocksCommand(bob, "/spawn"));
        assertEquals("", bob.readChat());
    }
}
