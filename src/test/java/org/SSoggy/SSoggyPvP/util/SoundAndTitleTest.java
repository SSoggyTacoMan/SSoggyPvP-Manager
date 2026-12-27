package org.SSoggy.SSoggyPvP.util;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SoundAndTitleTest {

    private final YamlConfiguration config = new YamlConfiguration();
    private final Player player = mock(Player.class);

    {
        config.setDefaults(TestServer.bundledConfig());
        when(player.getLocation()).thenReturn(new Location(null, 0, 0, 0));
    }

    @Test
    void playsBukkitNamesAndSoundKeys() {
        config.set("sounds.zone-enter", "ui_button_click");
        SoundUtil.playConfigured(player, config, "zone-enter");
        verify(player).playSound(any(Location.class), eq(Sound.UI_BUTTON_CLICK), eq(1f), eq(1f));

        config.set("sounds.zone-enter", "mypack:Airhorn");
        SoundUtil.playConfigured(player, config, "zone-enter");
        verify(player).playSound(any(Location.class), eq("mypack:airhorn"), eq(1f), eq(1f));
    }

    @Test
    void staysSilentWhenOffEmptyOrUnknown() {
        config.set("sounds.zone-enter", "");
        config.set("sounds.zone-exit", "NOT_A_SOUND");
        SoundUtil.playConfigured(player, config, "zone-enter");
        SoundUtil.playConfigured(player, config, "zone-exit");
        config.set("sounds.enabled", false);
        SoundUtil.playConfigured(player, config, "debt-start");
        verifyNoInteractions(player);
    }

    @Test
    void unknownSoundsAreReported() {
        config.set("sounds.zone-exit", "NOT_A_SOUND");
        List<String> log = new ArrayList<>();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord entry) {
                log.add(String.valueOf(entry.getParameters()[1]));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        SoundUtil.warnAboutUnknownSounds(config, logger);
        assertEquals(List.of("zone-exit"), log);
    }

    @Test
    void titleFillsPlaceholdersAndRespectsTheSwitch() {
        TitleUtil.send(player, config, "debt-start", "%time%", "5s");
        verify(player).sendTitle("§c§lForced PvP", "§f5s §7remaining", 10, 40, 10);
        config.set("titles.enabled", false);
        TitleUtil.send(player, config, "debt-start", "%time%", "5s");
        verifyNoMoreInteractions(player);
    }
}
