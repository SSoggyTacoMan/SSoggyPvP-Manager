package org.SSoggy.SSoggyPvP.util;

import java.util.logging.Logger;

import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;

class ConfigUtilTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    private final YamlConfiguration config = new YamlConfiguration();

    @Test
    void wandMaterial() {
        assertEquals(Material.BLAZE_ROD, ConfigUtil.getWandMaterial(config));
        config.set("zone-wand-material", " golden_axe ");
        assertEquals(Material.GOLDEN_AXE, ConfigUtil.getWandMaterial(config));
        for (String unusable : new String[]{"NOPE", "AIR", "WATER"}) {
            config.set("zone-wand-material", unusable);
            assertEquals(Material.BLAZE_ROD, ConfigUtil.getWandMaterial(config), unusable);
        }
    }

    @Test
    void messagesMissingFromAnOldConfigComeFromTheJar() {
        config.setDefaults(TestServer.bundledConfig());
        config.set("messages.debt-started", "forced: %time%");
        assertEquals("forced: 5s", ConfigUtil.getMessage(config, "messages.debt-started", "%time%", "5s"));
        assertEquals("&aSidebar on.", ConfigUtil.getMessage(config, "messages.board-on"));
        assertEquals("", ConfigUtil.getMessage(config, "messages.unknown"));
    }

    @Test
    void enumsAndNumbersFallBack() {
        config.set("color", "blue");
        assertEquals(BarColor.BLUE, ConfigUtil.getEnum(config, "color", BarColor.class, BarColor.RED, LOGGER));
        config.set("color", "mauve");
        assertEquals(BarColor.RED, ConfigUtil.getEnum(config, "color", BarColor.class, BarColor.RED, LOGGER));
        config.set("number", -4);
        assertEquals(7, ConfigUtil.getAtLeast(config, "number", 0, 7, LOGGER));
        config.set("number", 4);
        assertEquals(4, ConfigUtil.getAtLeast(config, "number", 0, 7, LOGGER));
    }
}
