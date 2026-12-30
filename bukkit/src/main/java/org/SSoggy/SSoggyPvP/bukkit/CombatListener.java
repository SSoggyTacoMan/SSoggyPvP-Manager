package org.SSoggy.SSoggyPvP.bukkit;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import org.SSoggy.SSoggyPvP.PvPCore;

/** Finds the player behind every kind of attack and asks the shared code whether it is allowed. */
final class CombatListener implements Listener {

    /** Bukkit only gained a "harmful" category after 1.20, and some names changed along the way. */
    private static final Set<String> HARMFUL_EFFECTS = Set.of(
            "SLOW", "SLOWNESS", "SLOW_DIGGING", "MINING_FATIGUE", "HARM", "INSTANT_DAMAGE",
            "CONFUSION", "NAUSEA", "BLINDNESS", "HUNGER", "WEAKNESS", "POISON", "WITHER", "LEVITATION",
            "UNLUCK", "DARKNESS", "INFESTED", "OOZING", "WEAVING", "WIND_CHARGED");

    /** EntityDamageEvent#getDamageSource is missing on the first 1.20 releases. */
    private static final boolean HAS_DAMAGE_SOURCE = hasDamageSource();
    private static final Method GET_BASE_POTION_TYPE = findMethod(AreaEffectCloud.class, "getBasePotionType");
    private static final Method GET_POTION_EFFECTS = findMethod(PotionType.class, "getPotionEffects");
    private static final Method GET_CAUSING_PLAYER = findMethod(LightningStrike.class, "getCausingPlayer");

    private final BukkitPlatform platform;
    private final PvPCore core;
    private final Map<Entity, Player> explosionHitters = new WeakHashMap<>();

    CombatListener(BukkitPlatform platform, PvPCore core) {
        this.platform = platform;
        this.core = core;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (isBlocked(attackerOf(event), victim)) event.setCancelled(true);
    }

    /** Tags only hits that really landed, after every other plugin had its say. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageLanded(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(event);
        if (attacker == null || !platform.isKnownPlayer(attacker) || !platform.isRealPlayer(victim)) return;
        core.combat().onHit(platform.player(attacker), platform.player(victim));
    }

    /** Before 1.20.4 an explosion does not know who hit the crystal or TNT minecart, so remember it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosiveHit(EntityDamageByEntityEvent event) {
        if (HAS_DAMAGE_SOURCE) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof EnderCrystal) && !(entity instanceof ExplosiveMinecart)) return;
        Player attacker = attackerOf(event);
        if (attacker != null && platform.isKnownPlayer(attacker)) explosionHitters.put(entity, attacker);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCombust(EntityCombustByEntityEvent event) {
        if (event.getEntity() instanceof Player victim && isBlocked(attackerOf(event.getCombuster()), victim)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent event) {
        Player attacker = attackerOf(event.getPotion());
        if (attacker == null || !platform.isKnownPlayer(attacker) || !isHarmful(event.getPotion().getEffects())) return;
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player victim && isBlocked(attacker, victim)) event.setIntensity(victim, 0);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionSplashLanded(PotionSplashEvent event) {
        Player attacker = attackerOf(event.getPotion());
        if (attacker == null || !platform.isKnownPlayer(attacker) || !isHarmful(event.getPotion().getEffects())) return;
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player victim && platform.isRealPlayer(victim)
                    && event.getIntensity(victim) > 0 && !attacker.getUniqueId().equals(victim.getUniqueId())) {
                core.combat().onHit(platform.player(attacker), platform.player(victim));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLingeringCloud(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud cloud = event.getEntity();
        Player attacker = attackerOf(cloud);
        if (attacker == null || !platform.isKnownPlayer(attacker) || !isHarmful(cloud)) return;
        event.getAffectedEntities().removeIf(entity ->
                entity instanceof Player victim && isBlocked(attacker, victim));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLingeringCloudLanded(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud cloud = event.getEntity();
        Player attacker = attackerOf(cloud);
        if (attacker == null || !platform.isKnownPlayer(attacker) || !isHarmful(cloud)) return;
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player victim && platform.isRealPlayer(victim)
                    && !attacker.getUniqueId().equals(victim.getUniqueId())) {
                core.combat().onHit(platform.player(attacker), platform.player(victim));
            }
        }
    }

    private boolean isBlocked(Player attacker, Player victim) {
        return attacker != null && platform.isKnownPlayer(attacker) && platform.isRealPlayer(victim)
                && core.combat().blocksAttack(platform.player(attacker), platform.player(victim));
    }

    private Player attackerOf(EntityDamageByEntityEvent event) {
        Player attacker = attackerOf(event.getDamager());
        if (attacker == null) attacker = explosionHitters.get(event.getDamager());
        // the damage source also knows who set off end crystals, TNT minecarts and trident lightning
        if (attacker == null && HAS_DAMAGE_SOURCE && event.getDamageSource() != null
                && event.getDamageSource().getCausingEntity() instanceof Player player) {
            return player;
        }
        return attacker;
    }

    private static Player attackerOf(Entity damager) {
        Object source = damager;
        if (damager instanceof Projectile projectile) source = projectile.getShooter();
        else if (damager instanceof Tameable pet) source = pet.getOwner();
        else if (damager instanceof TNTPrimed tnt) source = tnt.getSource();
        else if (damager instanceof AreaEffectCloud cloud) source = cloud.getSource();
        else if (damager instanceof LightningStrike strike && GET_CAUSING_PLAYER != null) {
            try {
                source = GET_CAUSING_PLAYER.invoke(strike);
            } catch (ReflectiveOperationException ignored) {
                source = null;
            }
        }
        return source instanceof Player player ? player : null;
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private static boolean isHarmful(AreaEffectCloud cloud) {
        if (isHarmful(cloud.getCustomEffects())) return true;
        if (GET_BASE_POTION_TYPE != null && GET_POTION_EFFECTS != null) {
            try {
                Object potionType = GET_BASE_POTION_TYPE.invoke(cloud);
                if (potionType != null && GET_POTION_EFFECTS.invoke(potionType) instanceof Collection<?> effects) {
                    return isHarmful((Collection<PotionEffect>) effects);
                }
                return false;
            } catch (ReflectiveOperationException ignored) {
                // fall back to the legacy 1.20.1 API below
            }
        }
        PotionEffectType base = cloud.getBasePotionData() == null
                ? null : cloud.getBasePotionData().getType().getEffectType();
        return base != null && HARMFUL_EFFECTS.contains(base.getName());
    }

    private static boolean isHarmful(Iterable<PotionEffect> effects) {
        for (PotionEffect effect : effects) {
            if (HARMFUL_EFFECTS.contains(effect.getType().getName())) return true;
        }
        return false;
    }

    private static Method findMethod(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static boolean hasDamageSource() {
        try {
            EntityDamageEvent.class.getMethod("getDamageSource");
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
