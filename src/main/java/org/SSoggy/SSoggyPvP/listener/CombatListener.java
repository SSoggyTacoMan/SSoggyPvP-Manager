package org.SSoggy.SSoggyPvP.listener;

import org.bukkit.GameMode;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.util.ConfigUtil;
import org.SSoggy.SSoggyPvP.util.MessageUtil;

public class CombatListener implements Listener {

    private final PvPTogglePlugin plugin;
    private boolean debugEnabled; // cached debug flag

    public CombatListener(PvPTogglePlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }
    
    public void loadConfig() {
        this.debugEnabled = plugin.getConfig().getBoolean("debug", false);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player attacker = resolvePlayerAttacker(event.getDamager());
        if (attacker == null) return;
        if (attacker.equals(victim)) return;

        // Creative/spectator are outside normal PvP: vanilla already prevents damage
        // to/from them; don't cancel events, message, or combat-tag anyone.
        if (isPvPExemptGamemode(attacker) || isPvPExemptGamemode(victim)) return;

        if (debugEnabled) {
            plugin.getLogger().log(java.util.logging.Level.INFO, "[DEBUG] Combat: {0} -> {1} | damager type: {2}",
                    new Object[]{attacker.getName(), victim.getName(), event.getDamager().getType()});
        }

        boolean attackerPvP = plugin.getPvPManager().isEffectivePvPEnabled(attacker);
        boolean victimPvP   = plugin.getPvPManager().isEffectivePvPEnabled(victim);

        if (debugEnabled) {
            plugin.getLogger().log(java.util.logging.Level.INFO, "[DEBUG] Result: attackerPvP={0}, victimPvP={1}",
                    new Object[]{attackerPvP, victimPvP});
        }

        if (!attackerPvP) {
            MessageUtil.send(attacker,
                    ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-blocked-attacker",
                            "&c&l\u2718 &cYour PvP is off! &7Use &a/pvp on &7to fight."));
            event.setCancelled(true);
            return;
        }

        if (!victimPvP) {
            MessageUtil.send(attacker,
                    ConfigUtil.getMessage(plugin.getConfig(), "messages.pvp-blocked-victim",
                            "&c&l\u2718 &cThat player has PvP disabled!"));
            event.setCancelled(true);
            return;
        }

        // the hit lands: tag both players as in combat so neither can
        // toggle PvP off mid-fight (cancelled attacks must not tag anyone)
        plugin.getPvPManager().tagCombat(attacker);
        plugin.getPvPManager().tagCombat(victim);
    }

    private boolean isPvPExemptGamemode(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
    }

    private Player resolvePlayerAttacker(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        if (damager instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        if (damager instanceof Tameable tameable
                && tameable.isTamed()
                && tameable.getOwner() instanceof Player owner) {
            return owner;
        }
        // TNT placed by a player still counts as that player's attack
        if (damager instanceof TNTPrimed tnt
                && tnt.getSource() instanceof Player owner) {
            return owner;
        }
        // lingering potion thrown by a player
        if (damager instanceof AreaEffectCloud cloud
                && cloud.getSource() instanceof Player thrower) {
            return thrower;
        }
        return null;
    }
}
