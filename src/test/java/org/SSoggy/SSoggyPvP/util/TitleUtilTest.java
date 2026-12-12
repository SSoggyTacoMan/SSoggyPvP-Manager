package org.SSoggy.SSoggyPvP.util;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TitleUtilTest {

    @Test
    void testSendsTitleWithPlaceholders() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("titles.enabled", true)).thenReturn(true);
        when(config.getInt("titles.fade-in", 10)).thenReturn(5);
        when(config.getInt("titles.stay", 40)).thenReturn(60);
        when(config.getInt("titles.fade-out", 10)).thenReturn(15);

        Player player = mock(Player.class);

        TitleUtil.send(player, config, "debt-start", "&cDEF TITLE", "&f%time% &7left", "%time%", "1m 0s");

        verify(player).sendTitle("§cDEF TITLE", "§f1m 0s §7left", 5, 60, 15);
    }

    @Test
    void testDisabledSendsNothing() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("titles.enabled", true)).thenReturn(false);

        Player player = mock(Player.class);

        TitleUtil.send(player, config, "zone-enter", "T", "S");

        verify(player, never()).sendTitle(anyString(), anyString(), anyInt(), anyInt(), anyInt());
    }

    @Test
    void testNullSafe() {
        FileConfiguration config = mock(FileConfiguration.class);
        when(config.getBoolean("titles.enabled", true)).thenReturn(true);
        Player player = mock(Player.class);

        TitleUtil.send(null, config, "x", "T", "S");
        TitleUtil.send(player, null, "x", "T", "S");

        verify(player, never()).sendTitle(anyString(), anyString(), anyInt(), anyInt(), anyInt());
    }
}
