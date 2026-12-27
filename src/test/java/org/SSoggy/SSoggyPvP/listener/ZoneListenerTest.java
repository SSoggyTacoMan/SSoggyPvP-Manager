package org.SSoggy.SSoggyPvP.listener;

import java.io.File;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ZoneListenerTest {

    @TempDir
    File folder;
    private TestServer server;
    private ZoneListener listener;
    private Player player;

    @BeforeEach
    void setUp() {
        server = new TestServer(folder);
        listener = new ZoneListener(server.plugin);
        player = server.join("Steve");
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private void enter() {
        TestServer.place(player, server.world, 105, 64, 105);
    }

    @Test
    void walkingInAndOutIsAnnouncedOnce() {
        server.createZone("arena", server.world);
        Location outside = new Location(server.world, 99, 64, 105);
        Location inside = new Location(server.world, 100, 64, 105);

        listener.onPlayerMove(new PlayerMoveEvent(player, outside, inside));
        listener.onPlayerMove(new PlayerMoveEvent(player, inside, new Location(server.world, 101, 64, 105)));
        verify(player, times(1)).sendMessage(contains("entered"));
        verify(server.bossBars.get(0)).addPlayer(player);

        listener.onPlayerMove(new PlayerMoveEvent(player, inside, outside));
        verify(player, times(1)).sendMessage(contains("left"));
        verify(server.bossBars.get(0)).removeAll();
    }

    @Test
    void turningTheHeadIsIgnored() {
        server.createZone("arena", server.world);
        Location inside = new Location(server.world, 105, 64, 105);
        listener.onPlayerMove(new PlayerMoveEvent(player, inside, new Location(server.world, 105, 64, 105, 90, 0)));
        verify(player, never()).sendMessage(anyString());
    }

    @Test
    void teleportsRespawnsAndLoginsAreNoticedWithoutMovement() {
        server.createZone("arena", server.world);
        enter();
        listener.refresh();
        verify(player).sendMessage(contains("entered"));

        TestServer.place(player, TestServer.world("nether"), 105, 64, 105);
        listener.refresh();
        verify(player).sendMessage(contains("left"));
    }

    @Test
    void zoneCreatedAndDeletedAroundAStandingPlayer() {
        enter();
        listener.refresh();
        assertTrue(server.bossBars.isEmpty());

        server.createZone("arena", server.world);
        listener.refresh();
        assertEquals(1, server.bossBars.size());

        server.zones.deleteZone("arena");
        listener.refresh();
        verify(server.bossBars.get(0)).removeAll();
    }

    @Test
    void disablingTheBarOnReloadRemovesIt() {
        server.createZone("arena", server.world);
        enter();
        listener.refresh();
        server.config.set("zone-bossbar.enabled", false);
        listener.loadConfig();
        listener.refresh();
        verify(server.bossBars.get(0)).removeAll();
    }

    @Test
    void quittingFreesTheBarAndRejoiningShowsItAgain() {
        server.createZone("arena", server.world);
        enter();
        listener.refresh();
        listener.onPlayerQuit(new PlayerQuitEvent(player, ""));
        verify(server.bossBars.get(0)).removeAll();
        listener.refresh();
        assertEquals(2, server.bossBars.size());
    }

    @Test
    void exitMessageHasACooldown() {
        server.createZone("arena", server.world);
        for (int i = 0; i < 3; i++) {
            enter();
            listener.refresh();
            TestServer.place(player, server.world, 0, 64, 0);
            listener.refresh();
        }
        verify(player, times(3)).sendMessage(contains("entered"));
        verify(player, times(1)).sendMessage(contains("left"));
    }

    @Test
    void particleThatNeedsDataFallsBack() {
        server.config.set("zone-preview.particle", "REDSTONE");
        listener.loadConfig();
        assertTrue(server.log.stream().anyMatch(line -> line.contains("REDSTONE")));
    }

    private ItemStack wand(boolean tagged) {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer tags = mock(PersistentDataContainer.class);
        when(item.getType()).thenReturn(Material.BLAZE_ROD);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(tags);
        when(tags.has(any(), any())).thenReturn(tagged);
        return item;
    }

    private PlayerInteractEvent click(Action action, ItemStack item) {
        Block block = mock(Block.class);
        when(block.getLocation()).thenReturn(new Location(server.world, 1, 2, 3));
        when(block.getX()).thenReturn(1);
        when(block.getY()).thenReturn(2);
        when(block.getZ()).thenReturn(3);
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        when(event.getPlayer()).thenReturn(player);
        when(event.getAction()).thenReturn(action);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        when(event.getClickedBlock()).thenReturn(block);
        when(event.getItem()).thenReturn(item);
        return event;
    }

    @Test
    void wandSelectsCornersForAdminsOnly() {
        PlayerInteractEvent denied = click(Action.LEFT_CLICK_BLOCK, wand(true));
        listener.onPlayerInteract(denied);
        verify(denied, never()).setCancelled(true);

        when(player.hasPermission("pvptoggle.admin")).thenReturn(true);
        PlayerInteractEvent lookalike = click(Action.LEFT_CLICK_BLOCK, wand(false));
        listener.onPlayerInteract(lookalike);
        verify(lookalike, never()).setCancelled(true);

        PlayerInteractEvent left = click(Action.LEFT_CLICK_BLOCK, wand(true));
        listener.onPlayerInteract(left);
        listener.onPlayerInteract(click(Action.RIGHT_CLICK_BLOCK, wand(true)));
        verify(left).setCancelled(true);
        verify(player).sendMessage(contains("Position 1 §7set to §f1, 2, 3"));
        verify(player).sendMessage(contains("Position 2"));
        assertNotNull(server.zones.getSelection(player.getUniqueId())[1]);
    }

    @Test
    void previewOutlinesTheSelection() {
        when(player.hasPermission("pvptoggle.admin")).thenReturn(true);
        PlayerInventory inventory = mock(PlayerInventory.class);
        ItemStack wand = wand(true);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getItemInMainHand()).thenReturn(wand);
        server.zones.setPosition(player.getUniqueId(), 0, new Location(server.world, 0, 0, 0));
        server.zones.setPosition(player.getUniqueId(), 1, new Location(server.world, 1, 1, 1));

        listener.refresh();

        // a 2x2x2 box: 12 edges, 3 points each
        verify(player, times(36)).spawnParticle(eq(Particle.FLAME), anyDouble(), anyDouble(), anyDouble(), eq(1),
                eq(0d), eq(0d), eq(0d), eq(0d));
        verify(player, atLeastOnce()).spawnParticle(eq(Particle.FLAME), eq(2d), eq(2d), eq(2d), eq(1),
                eq(0d), eq(0d), eq(0d), eq(0d));
    }
}
