package org.SSoggy.SSoggyPvP;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.model.PvPState.Reason;
import org.SSoggy.SSoggyPvP.model.PvPZone;

import static org.junit.jupiter.api.Assertions.*;

/** Who can hurt whom, and why. */
class RulesTest {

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
    void bothPlayersNeedPvp() {
        assertFalse(server.hit(alice, bob));
        assertTrue(alice.readChat().contains("Your PvP is off"));
        server.data(alice).setPvpEnabled(true);
        server.seconds(2);
        assertFalse(server.hit(alice, bob));
        assertTrue(alice.readChat().contains("has PvP turned off"));
        server.data(bob).setPvpEnabled(true);
        assertTrue(server.hit(alice, bob));
    }

    @Test
    void blockedAttackNamesWhatProtects() {
        bothOn();
        server.zone("spawn", PvPZone.Type.SAFE);
        TestServer.enterZone(bob);
        assertFalse(server.hit(alice, bob));
        assertTrue(alice.readChat().contains("protected by a safe zone"));

        server.seconds(2);
        TestServer.enterZone(alice);
        assertFalse(server.hit(alice, bob));
        String chat = alice.readChat();
        assertTrue(chat.contains("forced off by a safe zone"), chat);
        assertFalse(chat.contains("/pvp on"), chat);
    }

    @Test
    void deathInAForcedFightIsAnnounced() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        TestServer.enterZone(bob);
        assertTrue(server.hit(alice, bob));
        server.core.onDeath(bob, alice);
        String said = String.join("\n", server.broadcasts);
        assertTrue(said.contains("Alice killed Bob"), said);
        assertTrue(said.contains("Bob died while PvP was forced on by a PvP zone"), said);
    }

    @Test
    void blockedMessageIsThrottled() {
        for (int i = 0; i < 5; i++) server.hit(alice, bob);
        assertEquals(1, alice.chat.size());
    }

    @Test
    void hurtingYourselfIsNotPvp() {
        assertFalse(server.core.combat().blocksAttack(alice, alice));
        assertFalse(server.core.combat().blocksAttack(null, alice));
        server.core.combat().onHit(alice, alice);
        assertFalse(server.core.combat().isInCombat(alice));
    }

    @Test
    void zonesDecideOverTheToggle() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        TestServer.enterZone(bob);
        assertEquals(Reason.PVP_ZONE, server.state(bob).reason());
        assertTrue(server.hit(alice, bob));

        server.core.combat().clear(alice.id());
        server.core.combat().clear(bob.id());
        bothOn();
        server.zone("arena", PvPZone.Type.SAFE);
        assertEquals(Reason.SAFE_ZONE, server.state(bob).reason());
        assertFalse(server.hit(alice, bob));
    }

    @Test
    void smallestZoneCountsWhereZonesOverlap() {
        server.core.zones().put(PvPZone.between("spawn", PvPZone.Type.SAFE, "world", new int[]{0, 0, 0}, new int[]{500, 300, 500}));
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        assertEquals(Reason.PVP_ZONE, server.state(alice).reason());
        alice.moveTo(50, 64, 50);
        assertEquals(Reason.SAFE_ZONE, server.state(alice).reason());
    }

    @Test
    void worldsAndTheZonesInThem() {
        server.set("pvp-worlds", List.of("World_The_End"), "safe-worlds", List.of("lobby"));
        alice.world = "world_the_end";
        assertEquals(Reason.PVP_WORLD, server.state(alice).reason());
        alice.world = "lobby";
        assertEquals(Reason.SAFE_WORLD, server.state(alice).reason());
        assertFalse(server.state(alice).on());

        server.core.zones().put(PvPZone.between("pit", PvPZone.Type.PVP, "lobby", new int[]{0, 0, 0}, new int[]{9, 99, 9}));
        assertEquals(Reason.PVP_ZONE, server.state(alice).reason());
    }

    @Test
    void fightersCannotEscapeIntoASafeZoneOrByRelogging() {
        bothOn();
        server.zone("spawn", PvPZone.Type.SAFE);
        server.hit(alice, bob);
        TestServer.enterZone(bob);
        assertEquals(Reason.COMBAT, server.state(bob).reason());
        assertTrue(server.hit(alice, bob));

        server.quit(bob);
        bob = server.join("Bob");
        TestServer.enterZone(bob);
        assertTrue(server.state(bob).on());

        server.seconds(11);
        assertEquals(Reason.SAFE_ZONE, server.state(bob).reason());
        assertTrue(bob.readChat().contains("no longer in combat"));
    }

    @Test
    void leavingAPvpZoneMidFightDoesNotMakeYouUntouchable() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        TestServer.enterZone(bob);
        server.hit(alice, bob);
        alice.moveTo(0, 64, 0);
        bob.moveTo(0, 64, 0);
        assertTrue(server.hit(alice, bob));
    }

    @Test
    void combatTagCountsDownAndRoundsUp() {
        bothOn();
        server.hit(alice, bob);
        assertEquals(10, server.core.combat().secondsLeft(bob));
        server.now += 9_500;
        assertEquals(1, server.core.combat().secondsLeft(bob));
        server.now += 500;
        assertFalse(server.core.combat().isInCombat(bob));
    }

    @Test
    void turningTheTagOffFreesEveryone() {
        bothOn();
        server.hit(alice, bob);
        server.set("combat-tag.seconds", 0);
        assertFalse(server.core.combat().isInCombat(bob));
        server.hit(alice, bob);
        assertFalse(server.core.combat().isInCombat(bob));
    }

    @Test
    void combatLoggersDieWhenEnabled() {
        server.set("combat-tag.kill-on-logout", true);
        bothOn();
        server.hit(alice, bob);
        bob.onKill = () -> server.core.onDeath(bob, null);
        server.quit(bob);
        assertTrue(server.broadcasts.get(0).contains("Bob left during combat"));
        assertTrue(server.broadcasts.get(1).contains("Alice killed Bob"));
        assertEquals(1, server.data(alice).getKills());

        alice.onKill = () -> fail("nobody is in combat any more");
        server.seconds(11);
        server.quit(alice);
    }

    @Test
    void stoppingTheServerKillsNobody() {
        server.set("combat-tag.kill-on-logout", true);
        bothOn();
        server.hit(alice, bob);
        bob.onKill = () -> fail("the server is stopping");
        server.core.stop();
        server.quit(bob);
    }

    @Test
    void commandsBlockedDuringCombat() {
        server.set("combat-tag.blocked-commands", List.of("spawn", "/Home"));
        bothOn();
        assertFalse(server.core.combat().blocksCommand(bob, "/spawn"));
        server.hit(alice, bob);
        assertTrue(server.core.combat().blocksCommand(bob, "/spawn"));
        assertTrue(server.core.combat().blocksCommand(bob, "/essentials:HOME base"));
        assertFalse(server.core.combat().blocksCommand(bob, "/msg Alice home"));
        bob.permissions.add(PvPCore.ADMIN_PERMISSION);
        assertFalse(server.core.combat().blocksCommand(bob, "/spawn"));
    }

    @Test
    void respawnProtectionEndsOnAttackOrInTime() {
        bothOn();
        server.core.onDeath(bob, alice);
        server.core.onRespawn(bob);
        assertEquals(Reason.PROTECTED, server.state(bob).reason());
        assertFalse(server.hit(alice, bob));

        assertTrue(server.hit(bob, alice)); // gives it up
        assertTrue(bob.readChat().contains("respawn protection is over"));
        assertTrue(server.hit(alice, bob));

        server.core.onDeath(bob, alice);
        server.core.onRespawn(bob);
        server.seconds(6);
        assertTrue(server.hit(alice, bob));

        server.core.combat().clear(bob.id());
        server.core.onDeath(bob, null); // fell off a cliff
        server.core.onRespawn(bob);
        assertNotEquals(Reason.PROTECTED, server.state(bob).reason());
    }

    @Test
    void eventsAndTruces() {
        FakePlayer admin = server.joinAdmin("Admin");
        server.zone("spawn", PvPZone.Type.SAFE);
        server.admin(admin, "event pvp 30s");
        assertTrue(server.broadcasts.get(0).contains("for 30s"));
        assertEquals("PvP event 30s", alice.bars.get(FakePlayer.Bar.EVENT).title());
        assertEquals(Reason.EVENT, server.state(alice).reason());
        assertTrue(server.hit(alice, bob));
        TestServer.enterZone(admin);
        assertFalse(server.state(admin).on(), "safe zones stay safe");

        server.seconds(15);
        assertEquals(0.5f, alice.bars.get(FakePlayer.Bar.EVENT).progress(), 0.04f);
        server.seconds(16);
        assertFalse(alice.bars.containsKey(FakePlayer.Bar.EVENT));
        assertFalse(server.state(alice).isForced());

        bothOn();
        server.admin(admin, "event truce");
        assertFalse(server.hit(alice, bob));
        server.seconds(300);
        assertEquals(Reason.TRUCE, server.state(alice).reason());
        assertEquals("Truce", server.join("Late").bars.get(FakePlayer.Bar.EVENT).title());
        server.admin(admin, "event stop");
        assertTrue(server.hit(alice, bob));
    }

    @Test
    void toggleMessages() {
        server.pvp(alice, "ON");
        assertTrue(server.data(alice).isPvpEnabled());
        assertEquals("⚔ PvP enabled. You can now fight other players.", alice.actionBar);
        server.pvp(alice, "on");
        assertTrue(alice.readChat().contains("already on"));
        server.pvp(alice, "toggle");
        assertFalse(server.data(alice).isPvpEnabled());

        server.data(alice).setPvpDebtSeconds(95);
        server.pvp(alice, "off");
        assertTrue(alice.readChat().contains("another 1m 35s"));
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        server.pvp(alice, "off");
        assertTrue(alice.readChat().contains("forced on by a PvP zone"));
        server.zone("arena", PvPZone.Type.SAFE);
        server.pvp(alice, "on");
        assertTrue(alice.readChat().contains("forced off by a safe zone"));
    }

    @Test
    void combatBlocksOffButNotOn() {
        server.zone("arena", PvPZone.Type.PVP);
        TestServer.enterZone(alice);
        TestServer.enterZone(bob);
        server.hit(alice, bob);
        bob.moveTo(0, 64, 0);
        server.pvp(bob, "on");
        assertTrue(server.data(bob).isPvpEnabled());
        server.pvp(bob, "off");
        assertTrue(server.data(bob).isPvpEnabled());
        assertTrue(bob.readChat().contains("Wait 10s"));
    }

    @Test
    void toggleCooldown() {
        server.set("toggle-cooldown-seconds", 30);
        server.pvp(alice, "on");
        server.pvp(alice, "off");
        assertTrue(server.data(alice).isPvpEnabled());
        assertTrue(alice.readChat().contains("Wait 30s"));
        server.seconds(30);
        server.pvp(alice, "off");
        assertFalse(server.data(alice).isPvpEnabled());
    }

    @Test
    void blockedAttackKeepsRespawnProtection() {
        bothOn();
        server.zone("spawn", PvPZone.Type.SAFE);
        server.core.onDeath(bob, alice);
        server.core.onRespawn(bob);
        assertEquals(Reason.PROTECTED, server.state(bob).reason());

        TestServer.enterZone(alice);
        assertFalse(server.hit(bob, alice));
        assertEquals(Reason.PROTECTED, server.state(bob).reason());
        assertFalse(bob.readChat().contains("protection is over"));

        alice.moveTo(0, 64, 0);
        assertTrue(server.hit(bob, alice));
        assertNotEquals(Reason.PROTECTED, server.state(bob).reason());
        assertTrue(bob.readChat().contains("protection is over"));
    }

    @Test
    void relogPreservesToggleCooldownAndRespawnProtection() {
        server.set("toggle-cooldown-seconds", 30, "respawn-protection-seconds", 20);
        server.pvp(bob, "on");
        server.quit(bob);
        bob = server.join("Bob");
        server.pvp(bob, "off");
        assertTrue(server.data(bob).isPvpEnabled());
        assertTrue(bob.readChat().contains("Wait 30s"));

        server.core.onDeath(bob, alice);
        server.core.onRespawn(bob);
        assertEquals(Reason.PROTECTED, server.state(bob).reason());
        server.quit(bob);
        bob = server.join("Bob");
        assertEquals(Reason.PROTECTED, server.state(bob).reason());
        server.seconds(21);
        assertNotEquals(Reason.PROTECTED, server.state(bob).reason());
    }

    @Test
    void reloadingRespawnProtectionToZeroSkipsPendingProtection() {
        bothOn();
        server.core.onDeath(bob, alice);
        server.set("respawn-protection-seconds", 0);
        server.core.onRespawn(bob);
        assertNotEquals(Reason.PROTECTED, server.state(bob).reason());
        assertTrue(bob.chat.isEmpty());
    }

    @Test
    void debtBlocksOffButAllowsOn() {
        server.data(bob).setPvpDebtSeconds(60);
        server.pvp(bob, "on");
        assertTrue(server.data(bob).isPvpEnabled());
        server.pvp(bob, "off");
        assertTrue(server.data(bob).isPvpEnabled());
        assertTrue(bob.readChat().contains("forced on for another"));
    }

    @Test
    void loggedOutKillerGetsCreditWithoutTouchingStalePlayer() {
        bothOn();
        server.set("playtime.kill-reduces-debt-seconds", 30, "playtime.death-reduces-debt-seconds", 20);
        server.data(alice).setPvpDebtSeconds(100);
        server.data(bob).setPvpDebtSeconds(100);
        assertTrue(server.hit(alice, bob));
        FakePlayer staleAlice = alice;
        server.quit(alice);
        staleAlice.chat.clear();

        server.core.onDeath(bob, null);
        assertEquals(1, server.data(staleAlice).getKills());
        assertEquals(100, server.data(staleAlice).getPvpDebtSeconds());
        assertTrue(staleAlice.chat.isEmpty());
        assertEquals(80, server.data(bob).getPvpDebtSeconds());
        assertTrue(server.broadcasts.stream().anyMatch(line -> line.contains("Alice killed Bob")));
    }

    @Test
    void playerResetClearsProtectionAndCooldown() {
        FakePlayer admin = server.joinAdmin("Admin");
        server.set("toggle-cooldown-seconds", 60, "respawn-protection-seconds", 30);
        server.pvp(bob, "on");
        server.core.onDeath(bob, alice);
        server.core.onRespawn(bob);
        assertEquals(Reason.PROTECTED, server.state(bob).reason());

        server.admin(admin, "player Bob reset");
        assertNotEquals(Reason.PROTECTED, server.state(bob).reason());
        server.pvp(bob, "on");
        assertTrue(server.data(bob).isPvpEnabled());
    }
}
