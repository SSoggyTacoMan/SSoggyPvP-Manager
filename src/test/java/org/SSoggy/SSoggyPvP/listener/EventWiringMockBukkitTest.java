package org.SSoggy.SSoggyPvP.listener;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.WorldMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PvPManager;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Uses MockBukkit (v1.20, matching the 1.20.4 target API) for real event-bus wiring checks.
 */
class EventWiringMockBukkitTest {

    private ServerMock server;
    private PvPTogglePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addWorld(new WorldMock());
        plugin = MockBukkit.load(PvPTogglePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void combatListenerIsWiredThroughMockBukkitEventBus() {
        PlayerMock attacker = server.addPlayer("Attacker");
        PlayerMock victim = server.addPlayer("Victim");
        PvPManager pvpManager = plugin.getPvPManager();
        pvpManager.getPlayerData(attacker.getUniqueId()).setPvpEnabled(true);
        pvpManager.getPlayerData(victim.getUniqueId()).setPvpEnabled(true);

        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(
                attacker, victim, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 2.0);
        server.getPluginManager().callEvent(event);

        assertFalse(event.isCancelled());
        assertTrue(pvpManager.isInCombat(attacker));
        assertTrue(pvpManager.isInCombat(victim));
    }

    @Test
    void disabledVictimCancelsDamageThroughRealListenerWiring() {
        PlayerMock attacker = server.addPlayer("Attacker2");
        PlayerMock victim = server.addPlayer("Victim2");
        PvPManager pvpManager = plugin.getPvPManager();
        pvpManager.getPlayerData(attacker.getUniqueId()).setPvpEnabled(true);
        pvpManager.getPlayerData(victim.getUniqueId()).setPvpEnabled(false);

        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(
                attacker, victim, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 2.0);
        server.getPluginManager().callEvent(event);

        assertTrue(event.isCancelled());
        assertFalse(pvpManager.isInCombat(attacker));
        assertFalse(pvpManager.isInCombat(victim));
    }
}
