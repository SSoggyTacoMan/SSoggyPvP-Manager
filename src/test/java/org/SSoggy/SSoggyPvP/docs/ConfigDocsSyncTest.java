package org.SSoggy.SSoggyPvP.docs;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfigDocsSyncTest {

    private static final Path ROOT = Paths.get("").toAbsolutePath();
    private static final Path CONFIG = ROOT.resolve("src/main/resources/config.yml");

    private static String read(String relative) throws Exception {
        return Files.readString(ROOT.resolve(relative), StandardCharsets.UTF_8);
    }

    @Test
    void generatedConfigReferenceMatchesReadmeAndDocsSite() throws Exception {
        String expected = ConfigDocsGenerator.buildReference(CONFIG);
        for (String target : ConfigDocsGenerator.TARGET_FILES) {
            String content = read(target);
            String actual = ConfigDocsGenerator.extractBlock(ROOT.resolve(target), content);
            assertNotNull(actual, "missing AUTO-GENERATED config markers in " + target);
            assertEquals(expected, actual,
                    target + " config reference is stale; run tools/generate-config-docs.sh");
        }
    }

    @Test
    void generatedReferenceCoversEveryShippedConfigKey() throws Exception {
        List<ConfigDocsGenerator.Entry> entries = ConfigDocsGenerator.parseEntries(
                Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
        assertTrue(entries.size() > 80, "expected full config key table, got " + entries.size());
        String block = ConfigDocsGenerator.buildReference(CONFIG);
        for (ConfigDocsGenerator.Entry entry : entries) {
            assertTrue(block.contains("`" + entry.key() + "`"), "missing config key in docs: " + entry.key());
        }
        // legacy keys are not active keys in the shipped v2 config
        assertFalse(block.contains("`playtime.hours-per-cycle`"));
        assertFalse(block.contains("`playtime.forced-minutes`"));
        assertTrue(block.contains("`config-version`"));
        assertTrue(block.contains("`playtime.solo-accumulate`"));
        assertTrue(block.contains("`playtime.solo-forced`"));
    }

    @Test
    void commandsAndPermissionsMatchPluginYml() throws Exception {
        YamlConfiguration pluginYml = YamlConfiguration.loadConfiguration(
                new File(ROOT.toFile(), "src/main/resources/plugin.yml"));
        String readme = read("README.md");
        String commands = read("docs/commands.md");

        ConfigurationSection commandSection = pluginYml.getConfigurationSection("commands");
        assertNotNull(commandSection);
        for (String command : commandSection.getKeys(false)) {
            String needle = "/" + command;
            assertTrue(readme.contains(needle), "README missing command " + needle);
            assertTrue(commands.contains(needle), "docs/commands.md missing command " + needle);
        }

        List<String> requiredSubcommands = List.of(
                "/pvp on", "/pvp off", "/pvp toggle", "/pvp status", "/pvp menu", "/pvp board",
                "/pvpadmin wand", "/pvpadmin zone create", "/pvpadmin zone delete",
                "/pvpadmin zone list", "/pvpadmin zone info",
                "/pvpadmin player <name> info", "/pvpadmin player <name> reset",
                "/pvpadmin player <name> setdebt", "/pvpadmin player <name> setpvp",
                "/pvpadmin reload");
        for (String command : requiredSubcommands) {
            assertTrue(readme.contains(command), "README missing " + command);
            assertTrue(commands.contains(command), "docs/commands.md missing " + command);
        }

        // Read raw lines because Bukkit's YamlConfiguration splits dotted permission keys into sections.
        List<String> pluginLines = Files.readAllLines(
                ROOT.resolve("src/main/resources/plugin.yml"), StandardCharsets.UTF_8);
        boolean inPermissions = false;
        int checked = 0;
        for (String line : pluginLines) {
            if (!line.startsWith(" ") && !line.startsWith("\t")) {
                inPermissions = line.trim().equals("permissions:");
                continue;
            }
            if (inPermissions && line.startsWith("  ") && !line.startsWith("    ")) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    String permission = line.substring(2, colon).trim();
                    assertTrue(readme.contains("`" + permission + "`"), "README missing permission " + permission);
                    assertTrue(commands.contains("`" + permission + "`"),
                            "docs/commands.md missing permission " + permission);
                    checked++;
                }
            }
        }
        assertEquals(3, checked, "expected 3 permissions in plugin.yml");
    }

    @Test
    void versionMatchesAcrossPomReadmeAndModrinth() throws Exception {
        String pom = read("pom.xml");
        Matcher matcher = Pattern.compile("<version>([^<]+)</version>").matcher(pom);
        assertTrue(matcher.find());
        String version = matcher.group(1);
        assertFalse(version.contains("SNAPSHOT"), "project version must not be a SNAPSHOT");
        assertTrue(read("README.md").contains("Version " + version));
        assertTrue(read("MODRINTH.md").contains("Version " + version));
        assertTrue(read("src/main/resources/plugin.yml").contains("version: ${project.version}"));
    }

    @Test
    void removedSimtimeCommandIsNotDocumentedAsActive() throws Exception {
        assertFalse(read("README.md").contains("simtime"));
        assertFalse(read("docs/commands.md").contains("simtime"));
        assertFalse(read("docs/configuration.md").contains("simtime"));
        assertTrue(read("docs/upgrade.md").contains("simtime"));
    }
}
