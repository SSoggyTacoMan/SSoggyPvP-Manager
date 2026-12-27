package org.SSoggy.SSoggyPvP;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The code has no fallback texts of its own, so every key it reads must exist in the bundled config. */
class BundledFilesTest {

    private static final Pattern KEY = Pattern.compile(
            "\"((?:messages|status|gui|playtime|titles|sounds|scoreboard|zone-[a-z-]+|kill-feed|combat-tag)\\.[a-z.-]+[a-z])\"");
    private static final Pattern SOUND_OR_TITLE = Pattern.compile(
            "(SoundUtil\\.playConfigured|TitleUtil\\.send)\\(player, [a-zA-Z.()]+, (?:enabled \\? )?\"([a-z-]+)\"");
    private static final Set<String> LEGACY = Set.of("playtime.hours-per-cycle", "playtime.forced-minutes");

    private final YamlConfiguration config = TestServer.bundledConfig();

    @Test
    void everyKeyUsedInTheCodeIsInTheConfig() throws IOException {
        Set<String> missing = new TreeSet<>();
        int found = 0;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                Matcher keys = KEY.matcher(source);
                while (keys.find()) {
                    found++;
                    if (!config.contains(keys.group(1)) && !LEGACY.contains(keys.group(1))) missing.add(keys.group(1));
                }
                Matcher named = SOUND_OR_TITLE.matcher(source);
                while (named.find()) {
                    String key = (named.group(1).startsWith("Sound") ? "sounds." : "titles.") + named.group(2);
                    if (!config.contains(key)) missing.add(key);
                }
            }
        }
        assertEquals(Set.of(), missing);
        assertTrue(found > 60, "the pattern should still match the code, found " + found);
    }

    @Test
    void everyConfiguredNameExists() {
        assertDoesNotThrow(() -> Material.valueOf(config.getString("zone-wand-material")));
        assertDoesNotThrow(() -> Particle.valueOf(config.getString("zone-preview.particle")));
        for (String bar : new String[]{"playtime.bossbar", "zone-bossbar"}) {
            assertDoesNotThrow(() -> BarColor.valueOf(config.getString(bar + ".color")));
            assertDoesNotThrow(() -> BarStyle.valueOf(config.getString(bar + ".style")));
        }
        for (String key : config.getConfigurationSection("sounds").getKeys(false)) {
            if (!key.equals("enabled")) assertDoesNotThrow(() -> Sound.valueOf(config.getString("sounds." + key)));
        }
    }

    @Test
    void onAndOffSurviveYamlBooleans() {
        assertEquals("&aon", config.getString("status.on"));
        assertEquals("&coff", config.getString("status.off"));
    }

    @Test
    void pluginYmlIsFilteredAndPointsAtTheMainClass() throws Exception {
        YamlConfiguration plugin = new YamlConfiguration();
        plugin.loadFromString(new String(getClass().getResourceAsStream("/plugin.yml").readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8));

        assertTrue(plugin.getString("version").matches("\\d+\\.\\d+\\.\\d+.*"), plugin.getString("version"));
        assertEquals(PvPTogglePlugin.class.getName(), plugin.getString("main"));
        assertFalse(plugin.getString("description").contains("$"));
        for (String command : new String[]{"pvp", "pvpadmin"}) {
            String permission = plugin.getString("commands." + command + ".permission");
            assertTrue(plugin.getConfigurationSection("permissions").getKeys(true).contains(permission)
                    || plugin.saveToString().contains(permission + ":"), permission);
        }
    }
}
