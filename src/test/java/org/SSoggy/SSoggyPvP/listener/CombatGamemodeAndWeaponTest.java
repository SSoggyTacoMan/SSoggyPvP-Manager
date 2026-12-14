package org.SSoggy.SSoggyPvP.listener;

import java.util.logging.Logger;

import org.bukkit.GameMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.PvPManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Edge-case coverage for combat weapons, pets and non-survival gamemodes. */
class CombatGamemodeAndWeaponTest {

    private CombatListener listener;
    private PvPManager pvpManager;

    @BeforeEach
    void setUp() {
        PvPTogglePlugin plugin = mock(PvPTogglePlugin.class);
        pvpManager = mock(PvPManager.class);
        FileConfiguration config = mock(FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getPvPManager()).thenReturn(pvpManager);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(config.getBoolean("debug", false)).thenReturn(false);
        when(config.getString(eq("messages.pvp-blocked-attacker"), anyString())).thenReturn("attacker blocked");
        when(config.getString(eq("messages.pvp-blocked-victim"), anyString())).thenReturn("victim blocked");
        listener = new CombatListener(plugin);
    }

    private EntityDamageByEntityEvent event(Player victim, org.bukkit.entity.Entity damager) {
        EntityDamageByEntityEvent event = mock(EntityDamageByEntityEvent.class);
        when(event.getEntity()).thenReturn(victim);
        when(event.getDamager()).thenReturn(damager);
        return event;
    }

    @Test
    void tridentAndFishingHookAreResolvedAsPlayerProjectiles() {
        Player victim = mock(Player.class);
        Player shooter = mock(Player.class);
        Trident trident = mock(Trident.class);
        when(trident.getShooter()).thenReturn(shooter);
        when(pvpManager.isEffectivePvPEnabled(shooter)).thenReturn(true);
        when(pvpManager.isEffectivePvPEnabled(victim)).thenReturn(true);

        EntityDamageByEntityEvent tridentEvent = event(victim, trident);
        listener.onEntityDamageByEntity(tridentEvent);
        verify(tridentEvent, never()).setCancelled(anyBoolean());
        verify(pvpManager).tagCombat(shooter);
        verify(pvpManager).tagCombat(victim);

        Player victim2 = mock(Player.class);
        Player angler = mock(Player.class);
        FishHook hook = mock(FishHook.class);
        when(hook.getShooter()).thenReturn(angler);
        when(pvpManager.isEffectivePvPEnabled(angler)).thenReturn(false);
        when(pvpManager.isEffectivePvPEnabled(victim2)).thenReturn(true);

        EntityDamageByEntityEvent hookEvent = event(victim2, hook);
        listener.onEntityDamageByEntity(hookEvent);
        verify(hookEvent).setCancelled(true); // fishing rod hit from PvP-off player must be cancelled
    }

    @Test
    void lingeringPotionAndPetRespectThrowerAndOwnerPvPState() {
        Player victim = mock(Player.class);
        Player thrower = mock(Player.class);
        AreaEffectCloud cloud = mock(AreaEffectCloud.class);
        when(cloud.getSource()).thenReturn(thrower);
        when(pvpManager.isEffectivePvPEnabled(thrower)).thenReturn(false);
        when(pvpManager.isEffectivePvPEnabled(victim)).thenReturn(true);

        EntityDamageByEntityEvent potionEvent = event(victim, cloud);
        listener.onEntityDamageByEntity(potionEvent);
        verify(potionEvent).setCancelled(true);

        Player victim2 = mock(Player.class);
        Player owner = mock(Player.class);
        Tameable pet = mock(Tameable.class);
        when(pet.isTamed()).thenReturn(true);
        when(pet.getOwner()).thenReturn(owner);
        when(pvpManager.isEffectivePvPEnabled(owner)).thenReturn(true);
        when(pvpManager.isEffectivePvPEnabled(victim2)).thenReturn(false);

        EntityDamageByEntityEvent petEvent = event(victim2, pet);
        listener.onEntityDamageByEntity(petEvent);
        verify(petEvent).setCancelled(true);
        verify(pvpManager, never()).tagCombat(any());
    }

    @Test
    void untamedPetOrNonPlayerOwnerIsIgnored() {
        Player victim = mock(Player.class);
        Tameable pet = mock(Tameable.class);
        when(pet.isTamed()).thenReturn(false);
        EntityDamageByEntityEvent event = event(victim, pet);

        listener.onEntityDamageByEntity(event);

        verify(event, never()).setCancelled(anyBoolean());
        verifyNoInteractions(pvpManager);
    }

    @Test
    void creativeVictimIsIgnoredAndNotCombatTagged() {
        Player attacker = mock(Player.class);
        Player victim = mock(Player.class);
        when(attacker.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(victim.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(pvpManager.isEffectivePvPEnabled(attacker)).thenReturn(true);
        when(pvpManager.isEffectivePvPEnabled(victim)).thenReturn(true);
        EntityDamageByEntityEvent event = event(victim, attacker);

        listener.onEntityDamageByEntity(event);

        verify(event, never()).setCancelled(anyBoolean());
        verify(pvpManager, never()).tagCombat(any());
    }

    @Test
    void spectatorAttackerIsIgnored() {
        Player attacker = mock(Player.class);
        Player victim = mock(Player.class);
        when(attacker.getGameMode()).thenReturn(GameMode.SPECTATOR);
        when(victim.getGameMode()).thenReturn(GameMode.SURVIVAL);
        EntityDamageByEntityEvent event = event(victim, attacker);

        listener.onEntityDamageByEntity(event);

        verify(event, never()).setCancelled(anyBoolean());
        verifyNoInteractions(pvpManager);
    }

    @Test
    void survivalAndAdventureStillApplyNormalPvPRules() {
        Player attacker = mock(Player.class);
        Player victim = mock(Player.class);
        when(attacker.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(victim.getGameMode()).thenReturn(GameMode.ADVENTURE);
        when(pvpManager.isEffectivePvPEnabled(attacker)).thenReturn(true);
        when(pvpManager.isEffectivePvPEnabled(victim)).thenReturn(false);
        EntityDamageByEntityEvent event = event(victim, attacker);

        listener.onEntityDamageByEntity(event);

        verify(event).setCancelled(true);
        verify(pvpManager, never()).tagCombat(any());
    }
}
