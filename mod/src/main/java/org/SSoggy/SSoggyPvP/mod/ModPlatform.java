package org.SSoggy.SSoggyPvP.mod;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.storage.LevelResource;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.platform.Platform;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

final class ModPlatform implements Platform {

    private static final String WAND_TAG = "ssoggypvp_zone_wand";
    private static final ExecutorService SAVER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "SSoggyPvP save");
        thread.setDaemon(true); // the last save happens on the main thread anyway
        return thread;
    });

    private final MinecraftServer server;
    private final Logger logger;
    private final String version;
    private final Path configFolder;
    private final ModPermissions permissions;
    private final Map<UUID, ModPlayer> players = new ConcurrentHashMap<>();
    private final Map<String, Holder<SoundEvent>> soundsByBukkitName = new HashMap<>();
    private PvPCore core;
    private Item wandItem = Items.BLAZE_ROD;
    private SimpleParticleType previewParticle = ParticleTypes.FLAME;

    ModPlatform(MinecraftServer server, Logger logger, String version, Path configFolder, ModPermissions permissions) {
        this.server = server;
        this.logger = logger;
        this.version = version;
        this.configFolder = configFolder;
        this.permissions = permissions;
        for (Identifier id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!id.getNamespace().equals("minecraft")) continue;
            BuiltInRegistries.SOUND_EVENT.get(id).ifPresent(sound -> soundsByBukkitName.put(bukkitName(id), sound));
        }
    }

    /** "entity.player.levelup" gives "ENTITY_PLAYER_LEVELUP", so one config.yml works everywhere. */
    private static String bukkitName(Identifier id) {
        return id.getPath().replace('.', '_').toUpperCase(Locale.ROOT);
    }

    void setCore(PvPCore core) {
        this.core = core;
    }

    MinecraftServer server() {
        return server;
    }

    PvPCore core() {
        return core;
    }

    ModPlayer add(ServerPlayer player) {
        ModPlayer added = new ModPlayer(this, player);
        players.put(player.getUUID(), added);
        return added;
    }

    void remove(ServerPlayer player) {
        players.remove(player.getUUID());
    }

    /** Also accepts players who already left, such as the shooter of an arrow that is still flying. */
    ModPlayer player(ServerPlayer player) {
        ModPlayer known = players.get(player.getUUID());
        return known != null ? known : new ModPlayer(this, player);
    }

    /** False for fake/NPC ServerPlayers (e.g., Carpet bots, deployer actors). */
    boolean isRealPlayer(ServerPlayer player) {
        return players.containsKey(player.getUUID());
    }

    /** True for online real players and real players who previously joined (and later disconnected). */
    boolean isKnownPlayer(ServerPlayer player) {
        return players.containsKey(player.getUUID()) || (core != null && core.players().peek(player.getUUID()) != null);
    }

    /** Drains queued async saves before shutdown or reopening a singleplayer world. */
    void flushSaves() {
        try {
            SAVER.submit(() -> {}).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            logger.log(Level.WARNING, "Timed out waiting for pending saves to finish.", e);
        }
    }
    /** The game replaces the player object when someone respawns. */
    void updatePlayers() {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ModPlayer known = players.get(player.getUUID());
            if (known == null) core.onJoin(add(player));
            else known.update(player);
        }
    }

    boolean hasPermission(ServerPlayer player, String permission) {
        return permissions.check(player, permission);
    }

    @Override
    public String version() {
        return version;
    }

    @Override
    public File configFolder() {
        return configFolder.toFile();
    }

    /** Inside the world, because one game can have several. */
    @Override
    public File dataFolder() {
        return server.getWorldPath(LevelResource.ROOT).resolve(PvPMod.ID).toFile();
    }

    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    public Collection<? extends PvPPlayer> onlinePlayers() {
        return List.copyOf(players.values());
    }

    @Override
    public UUID findOfflinePlayer(String name) {
        return null;
    }

    @Override
    public void broadcast(String text) {
        server.getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(Component.literal(text)));
        logger.info(Text.stripColor(text));
    }

    @Override
    public void runAsync(Runnable task) {
        SAVER.execute(() -> PvPMod.guard(task));
    }

    @Override
    public void configChanged() {
        Config config = core.config();
        String item = config.getString("zone-wand-material").trim().toLowerCase(Locale.ROOT);
        Identifier itemId = Identifier.tryParse(item);
        wandItem = itemId == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(itemId).orElse(Items.AIR);
        if (wandItem == Items.AIR) {
            logger.log(Level.WARNING, "''{0}'' cannot be used for ''zone-wand-material'', using BLAZE_ROD.", item);
            wandItem = Items.BLAZE_ROD;
        }
        String particle = config.getString("zone-preview.particle").trim().toLowerCase(Locale.ROOT);
        Identifier particleId = Identifier.tryParse(particle);
        if (particleId != null && BuiltInRegistries.PARTICLE_TYPE.getOptional(particleId).orElse(null) instanceof SimpleParticleType simple) {
            previewParticle = simple;
        } else {
            logger.log(Level.WARNING, "''{0}'' cannot be used for ''zone-preview.particle'', using FLAME.", particle);
            previewParticle = ParticleTypes.FLAME;
        }
        for (String key : config.keys("sounds")) {
            String name = config.getString("sounds." + key);
            if (!key.equals("enabled") && !name.isBlank() && sound(name) == null) {
                logger.log(Level.WARNING, "Unknown sound ''{0}'' for ''sounds.{1}'' in config.yml, it will be silent.",
                        new Object[]{name, key});
            }
        }
    }

    /** Finds a sound by its Bukkit name or its key, or returns null. */
    Holder<SoundEvent> sound(String name) {
        if (name.indexOf('.') < 0 && name.indexOf(':') < 0) {
            return soundsByBukkitName.get(name.trim().toUpperCase(Locale.ROOT));
        }
        Identifier id = Identifier.tryParse(name.trim().toLowerCase(Locale.ROOT));
        return id == null ? null : Holder.direct(SoundEvent.createVariableRangeEvent(id));
    }

    SimpleParticleType previewParticle() {
        return previewParticle;
    }

    /** Text for an item, without the slanted letters the game gives to renamed items. */
    static Component itemText(String text) {
        MutableComponent component = Component.literal(text);
        return component.withStyle(style -> style.withItalic(false));
    }

    static void describe(ItemStack stack, String name, List<String> lore) {
        stack.set(DataComponents.CUSTOM_NAME, itemText(name));
        stack.set(DataComponents.LORE, new ItemLore(lore.stream().map(ModPlatform::itemText).toList()));
    }

    /** The wand carries a hidden tag, so renamed or look-alike items never match. */
    ItemStack createWand() {
        ItemStack wand = new ItemStack(wandItem);
        describe(wand, core.config().text("zone-wand-name"),
                List.of("§7Left click: set position 1", "§7Right click: set position 2"));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(WAND_TAG, true);
        wand.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return wand;
    }

    static boolean isWand(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(WAND_TAG, false);
    }
}
