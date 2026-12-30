package org.SSoggy.SSoggyPvP.manager;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.logging.Level;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.model.PvPState;
import org.SSoggy.SSoggyPvP.model.PvPState.Reason;
import org.SSoggy.SSoggyPvP.model.PvPZone;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** Decides whether a player's PvP is on, combining zones, worlds, events, debt and their own toggle. */
public final class PvPRules {

    private static final long MAX_SECONDS = 86_400L * 365;

    private final PvPCore core;
    private final Set<UUID> protectOnRespawn = new HashSet<>();
    private final Map<UUID, Long> protectedUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastToggle = new ConcurrentHashMap<>();
    private LongSupplier clock = System::currentTimeMillis;
    private List<String> pvpWorlds;
    private List<String> safeWorlds;
    private long protectionMillis;
    private long toggleCooldownMillis;

    public PvPRules(PvPCore core) {
        this.core = core;
        loadConfig();
    }

    public void loadConfig() {
        pvpWorlds = lowercase("pvp-worlds");
        safeWorlds = lowercase("safe-worlds");
        protectionMillis = core.config().getBetween("respawn-protection-seconds", 0, MAX_SECONDS, 0) * 1000;
        toggleCooldownMillis = core.config().getBetween("toggle-cooldown-seconds", 0, MAX_SECONDS, 0) * 1000;
        if (protectionMillis == 0) {
            protectOnRespawn.clear();
            protectedUntil.clear();
        }
    }

    private List<String> lowercase(String key) {
        return core.config().getStringList(key).stream().map(world -> world.toLowerCase(Locale.ROOT)).toList();
    }

    public void setClock(LongSupplier clock) {
        this.clock = clock;
    }

    /** The order of the checks here is the order of {@link Reason}. */
    public PvPState stateOf(PvPPlayer player) {
        PvPState state = decide(player);
        if (core.config().getBoolean("debug")) {
            core.platform().logger().log(Level.INFO, "[DEBUG] {0}: PvP {1} ({2})",
                    new Object[]{player.name(), state.on() ? "on" : "off", state.reason()});
        }
        return state;
    }

    private PvPState decide(PvPPlayer player) {
        if (protectionLeft(player) > 0) return PvPState.forced(Reason.PROTECTED);
        return stateIgnoringProtection(player);
    }

    PvPState stateIgnoringProtection(PvPPlayer player) {
        if (core.combat().isInCombat(player)) return PvPState.forced(Reason.COMBAT);
        return stateOutsideCombat(player);
    }

    /** What would decide without a fight going on. A fight itself hides that a zone or debt forced it. */
    public PvPState stateOutsideCombat(PvPPlayer player) {
        PvPZone zone = core.zones().at(player);
        String world = player.world().toLowerCase(Locale.ROOT);
        boolean inPvpZone = zone != null && zone.type() == PvPZone.Type.PVP;
        if (zone != null && !inPvpZone) return PvPState.forced(Reason.SAFE_ZONE);
        // a PvP zone is an exception to a safe world, just like a safe zone is one to a PvP world
        if (!inPvpZone && safeWorlds.contains(world)) return PvPState.forced(Reason.SAFE_WORLD);
        if (core.event().mode() == EventManager.Mode.TRUCE) return PvPState.forced(Reason.TRUCE);
        if (inPvpZone) return PvPState.forced(Reason.PVP_ZONE);
        if (pvpWorlds.contains(world)) return PvPState.forced(Reason.PVP_WORLD);
        if (core.event().mode() == EventManager.Mode.PVP) return PvPState.forced(Reason.EVENT);
        PlayerData data = core.players().get(player);
        if (data.getPvpDebtSeconds() > 0 && core.playtime().appliesTo(player)) return PvPState.forced(Reason.DEBT);
        return PvPState.toggle(data.isPvpEnabled());
    }

    /** Remembers that this player was killed by a player and is protected once they respawn. */
    public void protectAfterRespawn(UUID playerId) {
        if (protectionMillis > 0) protectOnRespawn.add(playerId);
    }

    public void onRespawn(PvPPlayer player) {
        if (!protectOnRespawn.remove(player.id()) || protectionMillis <= 0) return;
        protectedUntil.put(player.id(), clock.getAsLong() + protectionMillis);
        core.message(player, "respawn-protected", "%time%", Text.time(protectionMillis / 1000));
    }

    /** Attacking someone gives up the protection. */
    void endProtection(PvPPlayer attacker) {
        if (protectedUntil.remove(attacker.id()) != null) core.message(attacker, "respawn-protection-ended");
    }

    private long protectionLeft(PvPPlayer player) {
        Long until = protectedUntil.get(player.id());
        return until == null ? 0 : Math.max(0, until - clock.getAsLong());
    }

    public void tick() {
        long now = clock.getAsLong();
        protectedUntil.values().removeIf(until -> until <= now);
        lastToggle.values().removeIf(last -> last + toggleCooldownMillis <= now);
    }

    /** Clears transient rules state for an explicit admin reset. */
    public void clear(UUID playerId) {
        protectOnRespawn.remove(playerId);
        protectedUntil.remove(playerId);
        lastToggle.remove(playerId);
    }

    public void forget(UUID playerId) {
        // keep protectedUntil and lastToggle until expiry so relogging cannot skip cooldowns or lose protection
    }

    /** Handles {@code /pvp on} and {@code /pvp off}, telling the player what happened. */
    public void setToggle(PvPPlayer player, boolean on) {
        PlayerData data = core.players().get(player);
        PvPState state = stateOf(player);
        if (state.reason() == Reason.COMBAT && !on) {
            core.message(player, "in-combat", "%time%", Text.time(core.combat().secondsLeft(player)));
        } else if (state.reason() == Reason.DEBT && !on) {
            core.message(player, "pvp-forced-playtime", "%time%", Text.time(data.getPvpDebtSeconds()));
        } else if (state.isForced() && state.reason() != Reason.COMBAT && state.reason() != Reason.DEBT
                && state.reason() != Reason.PROTECTED) {
            core.message(player, state.on() ? "pvp-forced-on" : "pvp-forced-off",
                    "%reason%", core.status().reason(state));
        } else if (data.isPvpEnabled() == on) {
            core.message(player, on ? "pvp-already-on" : "pvp-already-off");
        } else if (toggleWaitSeconds(player) > 0) {
            core.message(player, "toggle-cooldown", "%time%", Text.time(toggleWaitSeconds(player)));
        } else {
            data.setPvpEnabled(on);
            lastToggle.put(player.id(), clock.getAsLong());
            core.requestSave();
            core.message(player, on ? "pvp-enabled" : "pvp-disabled");
            core.actionBar(player, on ? "pvp-enabled" : "pvp-disabled");
            core.sound(player, on ? "toggle-on" : "toggle-off");
            core.updateSidebar(player);
        }
    }

    private long toggleWaitSeconds(PvPPlayer player) {
        Long last = lastToggle.get(player.id());
        if (last == null || player.hasPermission(PvPCore.ADMIN_PERMISSION)) return 0;
        return Math.max(0, (last + toggleCooldownMillis - clock.getAsLong() + 999) / 1000);
    }
}
