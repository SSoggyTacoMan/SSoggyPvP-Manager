package org.SSoggy.SSoggyPvP.listener;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

/** Decides whether one player may hurt another, whatever the attack looks like. */
public class CombatListener implements Listener {

    private static final long NOTICE_INTERVAL_MILLIS = 1000;

    /** Bukkit only gained a "harmful" category after 1.20, and some names changed along the way. */
    private static final Set<String> HARMFUL_EFFECTS = Set.of(
            "SLOW", "SLOWNESS", "SLOW_DIGGING", "MINING_FATIGUE", "HARM", "INSTANT_DAMAGE",
            "CONFUSION", "NAUSEA", "BLINDNESS", "HUNGER", "WEAKNESS", "POISON", "WITHER", "LEVITATION",
            "UNLUCK", "DARKNESS", "GLOWING", "INFESTED", "OOZING", "WEAVING", "WIND_CHARGED");

    /** EntityDamageEvent#getDamageSource is missing on the first 1.20 releases. */
    private static final boolean HAS_DAMAGE_SOURCE = hasDamageSource();

    private final PvPTogglePlugin plugin;
    private final Map<UUID, Long> lastNotice = new HashMap<>();

    public CombatListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(event);
        if (isBlocked(attacker, victim)) {
            event.setCancelled(true);
            notifyBlocked(attacker);
        }
    }

    /** Tags only hits that really landed, after every other plugin had its say. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageLanded(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(event);
        if (attacker == null || attacker.equals(victim)) return;
        plugin.getPvPManager().tagCombat(attacker);
        plugin.getPvPManager().tagCombat(victim);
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
        if (attacker == null || !isHarmful(event.getPotion().getEffects())) return;
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player victim && isBlocked(attacker, victim)) {
                event.setIntensity(victim, 0);
                notifyBlocked(attacker);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLingeringCloud(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud cloud = event.getEntity();
        Player attacker = attackerOf(cloud);
        if (attacker == null || !isHarmful(cloud)) return;
        event.getAffectedEntities().removeIf(entity ->
                entity instanceof Player victim && isBlocked(attacker, victim));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastNotice.remove(event.getPlayer().getUniqueId());
    }

    private boolean isBlocked(Player attacker, Player victim) {
        return attacker != null && !attacker.equals(victim)
                && !(plugin.getPvPManager().isEffectivePvPEnabled(attacker)
                        && plugin.getPvPManager().isEffectivePvPEnabled(victim));
    }

    /** Tells the attacker why nothing happened, at most once a second. */
    private void notifyBlocked(Player attacker) {
        long now = System.currentTimeMillis();
        Long last = lastNotice.get(attacker.getUniqueId());
        if (last != null && now - last < NOTICE_INTERVAL_MILLIS) return;
        lastNotice.put(attacker.getUniqueId(), now);
        MessageUtil.send(attacker, ConfigUtil.getMessage(plugin.getConfig(),
                plugin.getPvPManager().isEffectivePvPEnabled(attacker)
                        ? "messages.pvp-blocked-victim" : "messages.pvp-blocked-attacker"));
    }

    private static Player attackerOf(EntityDamageByEntityEvent event) {
        Player attacker = attackerOf(event.getDamager());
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
        return source instanceof Player player ? player : null;
    }

    private static boolean isHarmful(AreaEffectCloud cloud) {
        if (isHarmful(cloud.getCustomEffects())) return true;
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

    private static boolean hasDamageSource() {
        try {
            EntityDamageEvent.class.getMethod("getDamageSource");
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
