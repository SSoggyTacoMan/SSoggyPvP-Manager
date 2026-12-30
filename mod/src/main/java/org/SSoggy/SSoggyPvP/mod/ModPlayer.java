package org.SSoggy.SSoggyPvP.mod;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.model.Menu;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

final class ModPlayer implements PvPPlayer {

    private static final String OBJECTIVE = "ssoggypvp";

    private final ModPlatform platform;
    private final Map<Bar, ServerBossEvent> bars = new EnumMap<>(Bar.class);
    private ServerPlayer player;
    private String sidebarTitle; // null = no sidebar
    private List<String> sidebarLines = List.of();

    ModPlayer(ModPlatform platform, ServerPlayer player) {
        this.platform = platform;
        this.player = player;
    }

    void update(ServerPlayer current) {
        if (current == player) return;
        // the old object can no longer receive anything; the next tick shows these again
        for (Bar bar : Bar.values()) hideBar(bar);
        player = current;
        hideSidebar();
    }

    @Override
    public UUID id() {
        return player.getUUID();
    }

    @Override
    public String name() {
        return player.getScoreboardName();
    }

    @Override
    public boolean isOnline() {
        return platform.server().getPlayerList().getPlayer(id()) != null;
    }

    @Override
    public boolean canSee(PvPPlayer other) {
        return true;
    }

    @Override
    public boolean hasPermission(String permission) {
        return platform.hasPermission(player, permission);
    }

    /** "minecraft:the_nether" is shortened to "the_nether"; worlds of mods keep their prefix. */
    @Override
    public String world() {
        String id = player.level().dimension().identifier().toString();
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    @Override
    public int x() {
        return player.blockPosition().getX();
    }

    @Override
    public int y() {
        return player.blockPosition().getY();
    }

    @Override
    public int z() {
        return player.blockPosition().getZ();
    }

    @Override
    public float yaw() {
        return player.getYRot();
    }

    @Override
    public float pitch() {
        return player.getXRot();
    }

    @Override
    public void send(String text) {
        player.sendSystemMessage(Component.literal(text));
    }

    @Override
    public void actionBar(String text) {
        player.sendSystemMessage(Component.literal(text), true);
    }

    @Override
    public void title(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
    }

    @Override
    public void sound(String name) {
        Holder<SoundEvent> sound = platform.sound(name);
        if (sound == null) return;
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.PLAYERS,
                player.getX(), player.getY(), player.getZ(), 1, 1, player.getRandom().nextLong()));
    }

    @Override
    public void showBar(Bar bar, String title, BarColor color, BarStyle style, float progress) {
        ServerBossEvent shown = bars.computeIfAbsent(bar, key -> {
            ServerBossEvent created = new ServerBossEvent(UUID.randomUUID(), Component.literal(title), convert(color), convert(style));
            created.addPlayer(player);
            return created;
        });
        shown.setName(Component.literal(title));
        shown.setColor(convert(color));
        shown.setOverlay(convert(style));
        float clamped = Float.isNaN(progress) ? 0f : Math.max(0f, Math.min(1f, progress));
        shown.setProgress(clamped);
    }

    private static BossEvent.BossBarColor convert(BarColor color) {
        return BossEvent.BossBarColor.valueOf(color.name());
    }

    private static BossEvent.BossBarOverlay convert(BarStyle style) {
        return switch (style) {
            case SOLID -> BossEvent.BossBarOverlay.PROGRESS;
            case SEGMENTED_6 -> BossEvent.BossBarOverlay.NOTCHED_6;
            case SEGMENTED_10 -> BossEvent.BossBarOverlay.NOTCHED_10;
            case SEGMENTED_12 -> BossEvent.BossBarOverlay.NOTCHED_12;
            case SEGMENTED_20 -> BossEvent.BossBarOverlay.NOTCHED_20;
        };
    }

    @Override
    public void hideBar(Bar bar) {
        ServerBossEvent shown = bars.remove(bar);
        if (shown != null) shown.removeAllPlayers();
    }

    /**
     * Only this player's game learns about the sidebar; the server's own scoreboard is not involved.
     * Steps aside while the server shows a sidebar of its own.
     */
    @Override
    public void showSidebar(String title, List<String> lines) {
        if (serverSidebar() != null) {
            hideSidebar();
            return;
        }
        if (!title.equals(sidebarTitle)) {
            hideSidebar();
            player.connection.send(new ClientboundSetObjectivePacket(objective(title), ClientboundSetObjectivePacket.METHOD_ADD));
            player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, objective(title)));
            sidebarTitle = title;
        }
        for (int i = 0; i < lines.size(); i++) {
            boolean unchanged = lines.size() == sidebarLines.size() && lines.get(i).equals(sidebarLines.get(i));
            if (unchanged) continue;
            player.connection.send(new ClientboundSetScorePacket("line" + i, OBJECTIVE, lines.size() - i,
                    Optional.of(Component.literal(lines.get(i))), Optional.of(BlankFormat.INSTANCE)));
        }
        for (int i = lines.size(); i < sidebarLines.size(); i++) {
            player.connection.send(new ClientboundResetScorePacket("line" + i, OBJECTIVE));
        }
        sidebarLines = List.copyOf(lines);
    }

    @Override
    public void hideSidebar() {
        if (sidebarTitle == null) return;
        Objective own = serverSidebar();
        if (own == null || !OBJECTIVE.equals(own.getName())) {
            player.connection.send(new ClientboundSetObjectivePacket(objective(sidebarTitle), ClientboundSetObjectivePacket.METHOD_REMOVE));
        }
        sidebarTitle = null;
        sidebarLines = List.of();
        if (own != null) player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, own));
    }

    private Objective serverSidebar() {
        return platform.server().getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
    }

    private static Objective objective(String title) {
        return new Objective(new Scoreboard(), OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal(title),
                ObjectiveCriteria.RenderType.INTEGER, false, BlankFormat.INSTANCE);
    }

    @Override
    public void openMenu(Menu menu) {
        if (player.containerMenu instanceof PvPChestMenu open) {
            open.fill(menu);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> {
            PvPChestMenu created = new PvPChestMenu(id, inventory, slot -> platform.core().status().click(this, slot));
            created.fill(menu);
            return created;
        }, Component.literal(menu.title())));
    }

    @Override
    public boolean hasMenuOpen() {
        return player.containerMenu instanceof PvPChestMenu;
    }

    @Override
    public void closeMenu() {
        player.closeContainer();
    }

    @Override
    public boolean giveWand() {
        return player.getInventory().add(platform.createWand());
    }

    @Override
    public boolean holdsWand() {
        return ModPlatform.isWand(player.getMainHandItem());
    }

    @Override
    public void particle(double x, double y, double z) {
        player.level().sendParticles(player, platform.previewParticle(), false, false, x, y, z, 1, 0, 0, 0, 0);
    }

    @Override
    public void kill() {
        player.kill(player.level());
    }
}
