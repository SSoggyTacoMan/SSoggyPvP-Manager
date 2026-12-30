package org.SSoggy.SSoggyPvP.manager;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** The combat tag: who fought a player moments ago, and what they cannot do because of it. */
public final class CombatManager {

    private static final long NOTICE_INTERVAL_MILLIS = 1000;
    private static final long MAX_TAG_SECONDS = 86_400L * 365;

    /** The credited opponent of a combat tag; survives if they disconnect before the victim dies. */
    public record Killer(UUID id, String name) {}

    private static final class Tag {
        private long until;
        private UUID opponentId;
        private String opponentName;
    }

    private final PvPCore core;
    private final Map<UUID, Tag> tags = new HashMap<>();
    private final Map<UUID, Long> lastNotice = new HashMap<>();
    private LongSupplier clock = System::currentTimeMillis;
    private long tagMillis; // 0 = off
    private boolean killOnLogout;
    private List<String> blockedCommands;

    public CombatManager(PvPCore core) {
        this.core = core;
        loadConfig();
    }

    public void loadConfig() {
        tagMillis = core.config().getBetween("combat-tag.seconds", 0, MAX_TAG_SECONDS, 10) * 1000;
        killOnLogout = core.config().getBoolean("combat-tag.kill-on-logout");
        blockedCommands = core.config().getStringList("combat-tag.blocked-commands").stream()
                .map(CombatManager::commandName).toList();
        // turning the tag off on reload must not leave players stuck in combat
        if (tagMillis == 0) tags.clear();
    }

    public void setClock(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Decides about an attack before it does damage. A blocked attacker is told why, at most once a second.
     * {@code attacker} may be null.
     */
    public boolean blocksAttack(PvPPlayer attacker, PvPPlayer victim) {
        if (attacker == null || attacker.id().equals(victim.id())) return false;
        // check both sides before removing respawn protection so a blocked swing never strips it
        PvPState attackerState = core.rules().stateIgnoringProtection(attacker);
        PvPState victimState = core.rules().stateOf(victim);
        if (attackerState.on() && victimState.on()) {
            core.rules().endProtection(attacker);
            return false;
        }

        long now = clock.getAsLong();
        Long last = lastNotice.get(attacker.id());
        if (last == null || now - last >= NOTICE_INTERVAL_MILLIS) {
            lastNotice.put(attacker.id(), now);
            explainBlock(attacker, attackerState, victimState);
        }
        return true;
    }

    /** Only suggests {@code /pvp on} when that would help. */
    private void explainBlock(PvPPlayer attacker, PvPState attackerState, PvPState victimState) {
        if (!attackerState.on() && attackerState.isForced()) {
            core.message(attacker, "pvp-forced-off", "%reason%", core.status().reason(attackerState));
        } else if (!attackerState.on()) {
            core.message(attacker, "pvp-blocked-attacker");
        } else if (victimState.isForced()) {
            core.message(attacker, "pvp-blocked-protected", "%reason%", core.status().reason(victimState));
        } else {
            core.message(attacker, "pvp-blocked-victim");
        }
    }

    /** Tags both players after a hit that did damage. */
    public void onHit(PvPPlayer attacker, PvPPlayer victim) {
        if (tagMillis == 0 || attacker == null || attacker.id().equals(victim.id())) return;
        tag(attacker, victim);
        tag(victim, attacker);
    }

    private void tag(PvPPlayer player, PvPPlayer opponent) {
        Tag tag = tags.get(player.id());
        if (tag == null) {
            tag = new Tag();
            tags.put(player.id(), tag);
            core.message(player, "combat-start");
        }
        tag.until = clock.getAsLong() + tagMillis;
        tag.opponentId = opponent.id();
        tag.opponentName = opponent.name();
    }

    public boolean isInCombat(PvPPlayer player) {
        return secondsLeft(player) > 0;
    }

    /** Seconds until the tag ends, rounded up; 0 when not in combat. */
    public long secondsLeft(PvPPlayer player) {
        Tag tag = tags.get(player.id());
        return tag == null ? 0 : Math.max(0, (tag.until - clock.getAsLong() + 999) / 1000);
    }

    public void clear(UUID playerId) {
        tags.remove(playerId);
    }

    /** Tags survive a quit so relogging cannot shake them off; this is what eventually frees them. */
    public void tick() {
        long now = clock.getAsLong();
        lastNotice.values().removeIf(last -> now - last >= NOTICE_INTERVAL_MILLIS);
        if (tags.isEmpty()) return;
        Map<UUID, PvPPlayer> online = core.onlineById();
        tags.entrySet().removeIf(entry -> {
            if (entry.getValue().until > now) return false;
            PvPPlayer player = online.get(entry.getKey());
            if (player != null) core.message(player, "combat-end");
            return true;
        });
    }

    public void onQuit(PvPPlayer player) {
        if (!killOnLogout || !isInCombat(player)) return;
        core.broadcast("combat-logout", "%player%", player.name());
        player.kill();
        tags.remove(player.id());
    }

    /** The opponent who gets credit when a player in combat dies without a direct killer, or null. */
    public Killer takeLoggedOutKiller(PvPPlayer victim) {
        if (!isInCombat(victim)) return null;
        Tag tag = tags.get(victim.id());
        return new Killer(tag.opponentId, tag.opponentName);
    }

    /** True, after telling the player, when {@code commandLine} may not be used during combat. */
    public boolean blocksCommand(PvPPlayer player, String commandLine) {
        if (blockedCommands.isEmpty() || !isInCombat(player) || player.hasPermission(PvPCore.ADMIN_PERMISSION)
                || !blockedCommands.contains(commandName(commandLine))) {
            return false;
        }
        core.message(player, "combat-command", "%time%", Text.time(secondsLeft(player)));
        return true;
    }

    /** "/essentials:Home base" gives "home". */
    private static String commandName(String commandLine) {
        String name = commandLine.trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        if (name.startsWith("/")) name = name.substring(1);
        return name.substring(name.indexOf(':') + 1);
    }
}
