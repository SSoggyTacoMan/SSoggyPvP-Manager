package org.SSoggy.SSoggyPvP.listener;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;
import org.SSoggy.SSoggyPvP.manager.ZoneManager;
import org.SSoggy.SSoggyPvP.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;
import java.util.logging.Logger;

import static org.mockito.Mockito.*;

class ZoneListenerTest {

    private PvPTogglePlugin plugin;
    private FileConfiguration config;
    private ZoneManager zoneManager;
    private Logger logger;
    private ZoneListener listener;

    private Player player;
    private PlayerInventory inventory;
    private PlayerInteractEvent event;
    private Block block;
    private Location blockLocation;
    private ItemStack wandItem;
    private ItemMeta wandMeta;

    @BeforeEach
    void setUp() {
        plugin = mock(PvPTogglePlugin.class);
        config = mock(FileConfiguration.class);
        zoneManager = mock(ZoneManager.class);
        logger = mock(Logger.class);

        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getZoneManager()).thenReturn(zoneManager);
        when(plugin.getLogger()).thenReturn(logger);

        when(config.getString("zone-wand-material")).thenReturn("GOLDEN_AXE");
        when(config.getInt("zone-exit-cooldowns.chat", 3)).thenReturn(3);
        when(config.getInt("zone-exit-cooldowns.actionbar", 0)).thenReturn(0);

        listener = new ZoneListener(plugin);

        player = mock(Player.class);
        inventory = mock(PlayerInventory.class);
        event = mock(PlayerInteractEvent.class);
        block = mock(Block.class);
        blockLocation = mock(Location.class);
        wandItem = mock(ItemStack.class);
        wandMeta = mock(ItemMeta.class);

        UUID playerId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.hasPermission("pvptoggle.admin")).thenReturn(true);
        when(player.getInventory()).thenReturn(inventory);
        when(player.spigot()).thenReturn(mock(Player.Spigot.class));

        when(event.getPlayer()).thenReturn(player);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        when(event.getClickedBlock()).thenReturn(block);

        when(block.getLocation()).thenReturn(blockLocation);
        when(block.getX()).thenReturn(10);
        when(block.getY()).thenReturn(64);
        when(block.getZ()).thenReturn(10);

        when(wandItem.getType()).thenReturn(Material.GOLDEN_AXE);
        when(wandItem.hasItemMeta()).thenReturn(true);
        when(wandItem.getItemMeta()).thenReturn(wandMeta);
        when(wandMeta.hasDisplayName()).thenReturn(true);
        when(wandMeta.getDisplayName()).thenReturn(ChatColor.YELLOW + "PvP Zone Selector");

        when(inventory.getItemInMainHand()).thenReturn(wandItem);
        when(event.getItem()).thenReturn(wandItem);
    }

    @Test
    void testInteractNoPermission() {
        when(player.hasPermission("pvptoggle.admin")).thenReturn(false);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractOffHand() {
        when(event.getHand()).thenReturn(EquipmentSlot.OFF_HAND);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractNullItem() {
        when(inventory.getItemInMainHand()).thenReturn(null);
        when(event.getItem()).thenReturn(null);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractAirItem() {
        when(wandItem.getType()).thenReturn(Material.AIR);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractWrongMaterial() {
        when(wandItem.getType()).thenReturn(Material.WOODEN_AXE);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractNoItemMeta() {
        when(wandItem.hasItemMeta()).thenReturn(false);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractNoDisplayName() {
        when(wandMeta.hasDisplayName()).thenReturn(false);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractWrongDisplayName() {
        when(wandMeta.getDisplayName()).thenReturn(ChatColor.YELLOW + "Wrong Wand");

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractNullBlock() {
        when(event.getClickedBlock()).thenReturn(null);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    @Test
    void testInteractLeftClickBlock() {
        when(event.getAction()).thenReturn(Action.LEFT_CLICK_BLOCK);

        try (MockedStatic<MessageUtil> mockedMessageUtil = mockStatic(MessageUtil.class)) {
            listener.onPlayerInteract(event);

            verify(event).setCancelled(true);
            verify(zoneManager).setPosition(player.getUniqueId(), 0, blockLocation);
            mockedMessageUtil.verify(() -> MessageUtil.send(eq(player), contains("Position 1")));
        }
    }

    @Test
    void testInteractRightClickBlock() {
        when(event.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);

        try (MockedStatic<MessageUtil> mockedMessageUtil = mockStatic(MessageUtil.class)) {
            listener.onPlayerInteract(event);

            verify(event).setCancelled(true);
            verify(zoneManager).setPosition(player.getUniqueId(), 1, blockLocation);
            mockedMessageUtil.verify(() -> MessageUtil.send(eq(player), contains("Position 2")));
        }
    }

    @Test
    void testInteractLeftClickAir() {
        when(event.getAction()).thenReturn(Action.LEFT_CLICK_AIR);

        listener.onPlayerInteract(event);

        verify(event, never()).setCancelled(true);
        verify(zoneManager, never()).setPosition(any(), anyInt(), any());
    }

    private PlayerMoveEvent mockMove(Location from, Location to) {
        PlayerMoveEvent moveEvent = mock(PlayerMoveEvent.class);
        when(moveEvent.getPlayer()).thenReturn(player);
        when(moveEvent.getFrom()).thenReturn(from);
        when(moveEvent.getTo()).thenReturn(to);
        return moveEvent;
    }

    @Test
    void testMoveSameBlock_NoZoneCheck() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location loc = new Location(world, 10, 64, 10);

        listener.onPlayerMove(mockMove(loc, loc));

        verify(zoneManager, never()).isInForcedPvPZone(any());
    }

    @Test
    void testMoveEnterZone_SendsMessageAndShowsBossBar() {
        when(config.getBoolean("zone-bossbar.enabled", true)).thenReturn(true);
        listener.loadConfig();

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location from = new Location(world, 0, 64, 0);
        Location to = new Location(world, 10, 64, 10);
        when(zoneManager.isInForcedPvPZone(from)).thenReturn(false);
        when(zoneManager.isInForcedPvPZone(to)).thenReturn(true);

        BossBar bar = mock(BossBar.class);
        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                    .thenReturn(bar);
            try (MockedStatic<MessageUtil> mockedMsg = mockStatic(MessageUtil.class)) {
                listener.onPlayerMove(mockMove(from, to));

                mockedMsg.verify(() -> MessageUtil.send(eq(player), contains("entered a forced PvP zone")));
            }
            verify(bar).addPlayer(player);
            verify(bar).setProgress(1.0);
            verify(bar, never()).removeAll();
        }
    }

    @Test
    void testMoveExitZone_SendsMessageAndHidesBossBar() {
        when(config.getBoolean("zone-bossbar.enabled", true)).thenReturn(true);
        listener.loadConfig();

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location from = new Location(world, 10, 64, 10);
        Location to = new Location(world, 30, 64, 30);
        when(zoneManager.isInForcedPvPZone(from)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(to)).thenReturn(false);

        BossBar bar = mock(BossBar.class);
        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                    .thenReturn(bar);
            // enter first so a bar exists, then leave
            when(zoneManager.isInForcedPvPZone(new Location(world, 0, 64, 0))).thenReturn(false);
            when(zoneManager.isInForcedPvPZone(from)).thenReturn(true);
            listener.onPlayerMove(mockMove(new Location(world, 0, 64, 0), from));
            verify(bar).addPlayer(player);

            try (MockedStatic<MessageUtil> mockedMsg = mockStatic(MessageUtil.class)) {
                listener.onPlayerMove(mockMove(from, to));
                mockedMsg.verify(() -> MessageUtil.send(eq(player), contains("left the forced PvP zone")));
            }
            verify(bar).removeAll();
        }
    }

    @Test
    void testMoveWorldChangeSameCoords_StillDetected() {
        // regression: teleporting to identical block coords in another world
        // must still trigger the zone enter check
        World w1 = mock(World.class);
        when(w1.getName()).thenReturn("world");
        World w2 = mock(World.class);
        when(w2.getName()).thenReturn("world_nether");
        Location from = new Location(w1, 10, 64, 10);
        Location to = new Location(w2, 10, 64, 10);
        when(zoneManager.isInForcedPvPZone(from)).thenReturn(false);
        when(zoneManager.isInForcedPvPZone(to)).thenReturn(true);

        try (MockedStatic<MessageUtil> mockedMsg = mockStatic(MessageUtil.class)) {
            listener.onPlayerMove(mockMove(from, to));
            mockedMsg.verify(() -> MessageUtil.send(eq(player), contains("entered a forced PvP zone")));
        }
    }

    @Test
    void testMoveWorldChangeOutOfZoneWorld_SameCoordsTriggersExit() {
        World zoneWorld = mock(World.class);
        when(zoneWorld.getName()).thenReturn("world");
        World otherWorld = mock(World.class);
        when(otherWorld.getName()).thenReturn("world_the_end");
        Location from = new Location(zoneWorld, 10, 64, 10);
        Location to = new Location(otherWorld, 10, 64, 10);
        when(zoneManager.isInForcedPvPZone(from)).thenReturn(true);
        when(zoneManager.isInForcedPvPZone(to)).thenReturn(false);

        try (MockedStatic<MessageUtil> mockedMsg = mockStatic(MessageUtil.class)) {
            listener.onPlayerMove(mockMove(from, to));
            mockedMsg.verify(() -> MessageUtil.send(eq(player), contains("left the forced PvP zone")));
        }
    }

    @Test
    void testRenderPreviews_DrawsEdgesForAdminHoldingWand() {
        when(config.getBoolean("zone-preview.enabled", true)).thenReturn(true);
        listener.loadConfig();

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location pos1 = new Location(world, 0, 64, 0);
        Location pos2 = new Location(world, 10, 70, 10);
        when(zoneManager.getSelection(player.getUniqueId())).thenReturn(new Location[]{pos1, pos2});

        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.List.of(player));

            listener.renderPreviews();

            verify(player, atLeastOnce()).spawnParticle(eq(org.bukkit.Particle.FLAME),
                    anyDouble(), anyDouble(), anyDouble(), anyInt(),
                    anyDouble(), anyDouble(), anyDouble(), anyDouble());
        }
    }

    @Test
    void testRenderPreviews_SkipsWithoutSelection() {
        when(config.getBoolean("zone-preview.enabled", true)).thenReturn(true);
        listener.loadConfig();
        when(zoneManager.getSelection(player.getUniqueId())).thenReturn(null);

        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.List.of(player));

            listener.renderPreviews();

            verify(player, never()).spawnParticle(any(org.bukkit.Particle.class),
                    anyDouble(), anyDouble(), anyDouble(), anyInt(),
                    anyDouble(), anyDouble(), anyDouble(), anyDouble());
        }
    }

    @Test
    void testQuit_CleansUpBossBar() {
        when(config.getBoolean("zone-bossbar.enabled", true)).thenReturn(true);
        listener.loadConfig();

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Location from = new Location(world, 0, 64, 0);
        Location to = new Location(world, 10, 64, 10);
        when(zoneManager.isInForcedPvPZone(from)).thenReturn(false);
        when(zoneManager.isInForcedPvPZone(to)).thenReturn(true);

        BossBar bar = mock(BossBar.class);
        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(() -> Bukkit.createBossBar(anyString(), any(BarColor.class), any(BarStyle.class)))
                    .thenReturn(bar);
            listener.onPlayerMove(mockMove(from, to));
            verify(bar).addPlayer(player);

            PlayerQuitEvent quitEvent = new PlayerQuitEvent(player, "Quit");
            listener.onPlayerQuit(quitEvent);
            verify(bar).removeAll();
            verify(zoneManager).clearSelection(player.getUniqueId());
        }
    }
}
