package org.SSoggy.SSoggyPvP.mod;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.slf4j.LoggerFactory;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.util.ErrorReporter;

/**
 * Runs the shared code on Fabric, Quilt, NeoForge and Forge. The mixins call the methods here, so the
 * loaders themselves only have to say where the config goes and who has which permission.
 */
public final class PvPMod {

    public static final String ID = "ssoggypvp";

    private record PendingLightning(UUID victimId, ServerPlayer attacker) {}

    private static final Logger LOGGER = createLogger();
    private static final ThreadLocal<Deque<PendingLightning>> PENDING_LIGHTNING = ThreadLocal.withInitial(ArrayDeque::new);

    private static Path configFolder;
    private static String version;
    private static ModPermissions permissions;
    private static ModPlatform platform;
    private static PvPCore core;

    private PvPMod() {}

    /** Called once by the entry point of each loader. */
    public static void init(String loader, String modVersion, Path configRoot, ModPermissions loaderPermissions) {
        version = modVersion;
        configFolder = configRoot.resolve(ID);
        permissions = loaderPermissions;
        ErrorReporter.start(LOGGER, loader, modVersion);
    }

    /** Sends java.util.logging messages to the game's own log. */
    private static Logger createLogger() {
        org.slf4j.Logger target = LoggerFactory.getLogger("SSoggyPvP-Manager");
        Logger logger = Logger.getLogger("SSoggyPvP-Manager");
        logger.setUseParentHandlers(false);
        SimpleFormatter formatter = new SimpleFormatter();
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord entry) {
                String message = formatter.formatMessage(entry);
                int level = entry.getLevel().intValue();
                if (level >= Level.SEVERE.intValue()) target.error(message, entry.getThrown());
                else if (level >= Level.WARNING.intValue()) target.warn(message, entry.getThrown());
                else target.info(message, entry.getThrown());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        return logger;
    }

    /** A mistake in this mod must never take the server down, so it is logged instead. */
    static boolean guard(BooleanSupplier action) {
        try {
            return action.getAsBoolean();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.log(Level.SEVERE, "Something went wrong in SSoggyPvP-Manager. Please report this.", e);
            ErrorReporter.report(e);
            return false;
        }
    }

    static void guard(Runnable action) {
        guard(() -> {
            action.run();
            return false;
        });
    }

    /** The first tick starts the shared code. In singleplayer this happens again for every world. */
    public static void onTick(MinecraftServer server) {
        PENDING_LIGHTNING.get().clear();
        guard(() -> {
            if (platform == null || platform.server() != server) {
                platform = new ModPlatform(server, LOGGER, version, configFolder, permissions);
                PvPCore started = new PvPCore(platform);
                platform.setCore(started);
                started.start();
                core = started;
            }
            platform.updatePlayers();
            core.tick();
        });
    }

    public static void onStop(MinecraftServer server) {
        PENDING_LIGHTNING.remove();
        if (core == null || platform.server() != server) return;
        platform.flushSaves();
        guard(core::stop);
        platform.flushSaves();
        core = null;
        platform = null;
        if (server.isDedicatedServer()) ErrorReporter.stop();
    }

    static PvPCore core() {
        return core;
    }

    static ModPlatform platform() {
        return platform;
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        guard(() -> ModCommands.register(dispatcher));
    }

    public static void onJoin(ServerPlayer player) {
        if (core != null) guard(() -> core.onJoin(platform.add(player)));
    }

    public static void onQuit(ServerPlayer player) {
        if (core == null) return;
        guard(() -> core.onQuit(platform.player(player)));
        platform.remove(player);
    }

    public static void onRespawn(ServerPlayer player, boolean keepAllPlayerData) {
        if (core == null) return;
        guard(() -> {
            platform.updatePlayers();
            if (!keepAllPlayerData) core.onRespawn(platform.player(player));
        });
    }

    /** Returns true when this damage must not happen. */
    public static boolean blocksDamage(ServerPlayer victim, ServerLevel level, DamageSource source) {
        if (core == null || victim.isDeadOrDying() || victim.isInvulnerableTo(level, source)) return false;
        ServerPlayer attacker = attackerOf(source);
        return attacker != null && platform.isRealPlayer(victim) && platform.isKnownPlayer(attacker)
                && guard(() -> core.combat().blocksAttack(platform.player(attacker), platform.player(victim)));
    }

    public static void onDamaged(ServerPlayer victim, DamageSource source) {
        if (core == null || !platform.isRealPlayer(victim)) return;
        ServerPlayer attacker = attackerOf(source);
        if (attacker == null && source.is(DamageTypes.LIGHTNING_BOLT)) {
            PendingLightning pending = PENDING_LIGHTNING.get().peek();
            if (pending != null && pending.victimId().equals(victim.getUUID())) attacker = pending.attacker();
        }
        if (attacker != null && platform.isKnownPlayer(attacker)) {
            ServerPlayer credited = attacker;
            guard(() -> core.combat().onHit(platform.player(credited), platform.player(victim)));
        }
    }

    /**
     * Returns true when a channeling lightning bolt must not strike or ignite the player.
     * When allowed, records the bolt's cause so {@link #onDamaged} only tags if vanilla accepts the hit.
     */
    public static boolean blocksLightning(ServerPlayer victim, ServerLevel level, LightningBolt bolt) {
        if (core == null || victim.isDeadOrDying() || victim.isInvulnerableTo(level, victim.damageSources().lightningBolt())) {
            return false;
        }
        ServerPlayer attacker = bolt.getCause();
        if (attacker == null || !platform.isRealPlayer(victim) || !platform.isKnownPlayer(attacker)) return false;
        if (guard(() -> core.combat().blocksAttack(platform.player(attacker), platform.player(victim)))) return true;
        if (!attacker.getUUID().equals(victim.getUUID())) {
            PENDING_LIGHTNING.get().push(new PendingLightning(victim.getUUID(), attacker));
        }
        return false;
    }

    public static void endLightning(ServerPlayer victim) {
        Deque<PendingLightning> stack = PENDING_LIGHTNING.get();
        if (!stack.isEmpty() && stack.peek().victimId().equals(victim.getUUID())) stack.pop();
    }

    /** Returns true when a potion effect from {@code source} must not reach the player. */
    public static boolean blocksEffect(ServerPlayer victim, MobEffectInstance effect, Entity source) {
        ServerPlayer attacker = playerBehind(source);
        return core != null && attacker != null && !victim.isDeadOrDying()
                && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && platform.isRealPlayer(victim) && platform.isKnownPlayer(attacker)
                && guard(() -> core.combat().blocksAttack(platform.player(attacker), platform.player(victim)));
    }

    /** Tags both players only after vanilla actually applied the harmful effect. */
    public static void onEffectApplied(ServerPlayer victim, MobEffectInstance effect, Entity source) {
        ServerPlayer attacker = playerBehind(source);
        if (core != null && attacker != null && !attacker.getUUID().equals(victim.getUUID())
                && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && platform.isRealPlayer(victim) && platform.isKnownPlayer(attacker)) {
            guard(() -> core.combat().onHit(platform.player(attacker), platform.player(victim)));
        }
    }

    public static void onDeath(ServerPlayer victim, DamageSource source) {
        if (core == null || !platform.isRealPlayer(victim)) return;
        guard(() -> {
            ServerPlayer direct = attackerOf(source);
            ServerPlayer killer = direct != null ? direct : victim.getKillCredit() instanceof ServerPlayer credited ? credited : null;
            if (killer != null && !platform.isKnownPlayer(killer)) killer = null;
            core.onDeath(platform.player(victim), killer == null ? null : platform.player(killer));
        });
    }

    /** Returns true when the click was meant for the zone wand. */
    public static boolean onBlockClick(ServerPlayer player, boolean left, int x, int y, int z) {
        return core != null && guard(() -> core.zoneTracker().onWandClick(platform.player(player), left, x, y, z));
    }

    public static boolean blocksCommand(ServerPlayer player, String command) {
        return core != null && guard(() -> core.combat().blocksCommand(platform.player(player), command));
    }

    private static ServerPlayer attackerOf(DamageSource source) {
        ServerPlayer attacker = playerBehind(source.getEntity());
        return attacker != null ? attacker : playerBehind(source.getDirectEntity());
    }

    /** The player who attacks, or who owns the pet, arrow or potion cloud that does. */
    private static ServerPlayer playerBehind(Entity entity) {
        Entity owner = entity;
        if (entity instanceof Projectile projectile) owner = projectile.getOwner();
        else if (entity instanceof AreaEffectCloud cloud) owner = cloud.getOwner();
        else if (entity instanceof OwnableEntity pet) owner = pet.getOwner();
        return owner instanceof ServerPlayer player ? player : null;
    }
}
