package org.SSoggy.SSoggyPvP.listener;

import java.io.File;

import org.bukkit.damage.DamageSource;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CombatListenerTest {

    @TempDir
    File folder;
    private TestServer server;
    private CombatListener listener;
    private Player attacker;
    private Player victim;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        listener = new CombatListener(server.plugin);
        attacker = server.join("Attacker");
        victim = server.join("Victim");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void pvp(boolean attackerOn, boolean victimOn) {
        server.data(attacker).setPvpEnabled(attackerOn);
        server.data(victim).setPvpEnabled(victimOn);
    }

    private EntityDamageByEntityEvent hit(Entity damager) {
        EntityDamageByEntityEvent event = mock(EntityDamageByEntityEvent.class);
        when(event.getEntity()).thenReturn(victim);
        when(event.getDamager()).thenReturn(damager);
        return event;
    }

    private boolean blocks(EntityDamageByEntityEvent event) {
        listener.onDamage(event);
        return mockingDetails(event).getInvocations().stream()
                .anyMatch(call -> call.getMethod().getName().equals("setCancelled") && call.getArgument(0).equals(true));
    }

    @Test
    void bothPlayersNeedPvp() {
        pvp(false, true);
        assertTrue(blocks(hit(attacker)));
        verify(attacker).sendMessage(contains("Your PvP is off"));
        pvp(true, false);
        assertTrue(blocks(hit(attacker)));
        pvp(true, true);
        assertFalse(blocks(hit(attacker)));
    }

    @Test
    void everyIndirectAttackCountsAsItsOwner() {
        Arrow arrow = mock(Arrow.class);
        when(arrow.getShooter()).thenReturn(attacker);
        Wolf wolf = mock(Wolf.class);
        when(wolf.getOwner()).thenReturn(attacker);
        TNTPrimed tnt = mock(TNTPrimed.class);
        when(tnt.getSource()).thenReturn(attacker);
        AreaEffectCloud cloud = mock(AreaEffectCloud.class);
        when(cloud.getSource()).thenReturn(attacker);

        for (Entity damager : new Entity[]{arrow, wolf, tnt, cloud}) {
            pvp(true, false);
            assertTrue(blocks(hit(damager)), damager.toString());
            pvp(true, true);
            assertFalse(blocks(hit(damager)), damager.toString());
        }
    }

    @Test
    void endCrystalIsTracedThroughTheDamageSource() {
        pvp(true, false);
        EntityDamageByEntityEvent event = hit(mock(EnderCrystal.class));
        DamageSource source = mock(DamageSource.class);
        when(source.getCausingEntity()).thenReturn(attacker);
        when(event.getDamageSource()).thenReturn(source);
        assertTrue(blocks(event));
    }

    @Test
    void mobsAndSelfDamageAreNotPvp() {
        pvp(false, false);
        assertFalse(blocks(hit(mock(Zombie.class))));
        assertFalse(blocks(hit(victim)));
        listener.onDamageLanded(hit(victim));
        assertFalse(server.pvp.isInCombat(victim));
    }

    @Test
    void onlyLandedHitsTagBothPlayers() {
        pvp(true, true);
        listener.onDamage(hit(attacker));
        assertFalse(server.pvp.isInCombat(victim)); // another plugin may still cancel it
        listener.onDamageLanded(hit(attacker));
        assertTrue(server.pvp.isInCombat(attacker));
        assertTrue(server.pvp.isInCombat(victim));
    }

    @Test
    void relogDoesNotShakeOffTheTag() {
        listener.onDamageLanded(hit(attacker));
        listener.onPlayerQuit(new PlayerQuitEvent(victim, ""));
        new PlayerListener(server.plugin).onPlayerQuit(new PlayerQuitEvent(victim, ""));
        assertTrue(server.pvp.isInCombat(victim));
    }

    @Test
    void blockedMessageIsThrottled() {
        pvp(true, false);
        for (int i = 0; i < 5; i++) listener.onDamage(hit(attacker));
        verify(attacker, times(1)).sendMessage(contains("turned off"));
    }

    @Test
    void blockedAttacksDoNotSetPlayersOnFire() {
        pvp(true, false);
        Arrow arrow = mock(Arrow.class);
        when(arrow.getShooter()).thenReturn(attacker);
        EntityCombustByEntityEvent event = new EntityCombustByEntityEvent(arrow, victim, 5);
        listener.onCombust(event);
        assertTrue(event.isCancelled());

        pvp(true, true);
        event = new EntityCombustByEntityEvent(arrow, victim, 5);
        listener.onCombust(event);
        assertFalse(event.isCancelled());
    }
}
