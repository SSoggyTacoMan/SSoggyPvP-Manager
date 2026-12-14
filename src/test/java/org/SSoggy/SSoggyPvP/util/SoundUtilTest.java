package org.SSoggy.SSoggyPvP.util;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class SoundUtilTest {

    @Test
    void testPlaysConfiguredSound() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("sounds.enabled", true)).thenReturn(true);
        when(config.getString("sounds.zone-enter")).thenReturn("entity_ender_dragon_growl");

        Player player = mock(Player.class);
        when(player.getLocation()).thenReturn(mock(Location.class));

        SoundUtil.playConfigured(player, config, "zone-enter");

        verify(player).playSound(any(Location.class), eq(Sound.ENTITY_ENDER_DRAGON_GROWL), eq(1.0f), eq(1.0f));
    }

    @Test
    void testSkipsWhenDisabled() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("sounds.enabled", true)).thenReturn(false);
        when(config.getString("sounds.zone-enter")).thenReturn("ENTITY_ENDER_DRAGON_GROWL");

        Player player = mock(Player.class);

        SoundUtil.playConfigured(player, config, "zone-enter");

        verify(player, never()).playSound(any(Location.class), any(Sound.class), anyFloat(), anyFloat());
    }

    @Test
    void testSkipsWhenKeyEmptyOrMissing() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("sounds.enabled", true)).thenReturn(true);
        when(config.getString("sounds.zone-exit")).thenReturn("");

        Player player = mock(Player.class);

        SoundUtil.playConfigured(player, config, "zone-exit");
        SoundUtil.playConfigured(player, config, "debt-start"); // unstubbed -> null

        verify(player, never()).playSound(any(Location.class), any(Sound.class), anyFloat(), anyFloat());
    }

    @Test
    void testSkipsUnknownSoundName() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("sounds.enabled", true)).thenReturn(true);
        when(config.getString("sounds.debt-start")).thenReturn("NOT_A_SOUND");

        Player player = mock(Player.class);

        SoundUtil.playConfigured(player, config, "debt-start");

        verify(player, never()).playSound(any(Location.class), any(Sound.class), anyFloat(), anyFloat());
    }

    @Test
    void testNullSafe() {
        Player player = mock(Player.class);
        FileConfiguration config = mock(FileConfiguration.class);

        SoundUtil.playConfigured(null, config, "zone-enter");
        SoundUtil.playConfigured(player, null, "zone-enter");
        SoundUtil.playConfigured(player, config, null);

        verify(player, never()).playSound(any(Location.class), any(Sound.class), anyFloat(), anyFloat());
    }
}
