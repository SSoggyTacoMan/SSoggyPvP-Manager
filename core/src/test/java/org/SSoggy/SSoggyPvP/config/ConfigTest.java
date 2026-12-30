package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.model.BarColor;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    @TempDir
    File folder;

    private Config load(String text) throws IOException {
        File file = new File(folder, "config.yml");
        Files.writeString(file.toPath(), text);
        return Config.load(file, LOGGER);
    }

    @Test
    void createsTheFileWithItsComments() throws IOException {
        File file = new File(folder, "new/config.yml");
        assertNotNull(Config.load(file, LOGGER));
        assertTrue(Files.readString(file.toPath()).startsWith("# SSoggyPvP-Manager"));
    }

    @Test
    void settingsMissingFromAnOldFileComeFromTheJar() throws IOException {
        Config config = load("messages:\n  debt-started: \"forced: %time%\"\nplaytime:\n  hours-per-cycle: 2\n");
        assertEquals("forced: 5s", config.text("messages.debt-started", "%time%", "5s"));
        assertEquals("§aSidebar on.", config.text("messages.board-on"));
        assertEquals(60, config.getLong("playtime.minutes-per-cycle"));
        assertFalse(config.isSet("playtime.minutes-per-cycle"));
        assertTrue(config.isSet("playtime.hours-per-cycle"));
        assertEquals("", config.text("messages.unknown"));
    }

    @Test
    void wrongKindsOfValuesFallBack() throws IOException {
        Config config = load("save-interval: often\npvp-worlds: end\nkill-feed: off\ncombat-tag:\n  seconds: -4\n"
                + "playtime:\n  bossbar:\n    color: mauve\n");
        assertEquals(5, config.getLong("save-interval"));
        assertEquals(List.of(), config.getStringList("pvp-worlds"));
        assertTrue(config.getBoolean("kill-feed.enabled"));
        assertEquals(10, config.getAtLeast("combat-tag.seconds", 0, 10));
        assertEquals(BarColor.RED, config.getEnum("playtime.bossbar.color", BarColor.class, BarColor.RED));
        assertEquals(BarColor.BLUE, load("a: blue").getEnum("a", BarColor.class, BarColor.RED));
    }

    @Test
    void brokenFileGivesNull() throws IOException {
        assertNull(load("messages:\n  a: \"unclosed\n"));
        assertNull(load("just text"));
        assertNotNull(load(""));
    }

    @Test
    void getBetweenRejectsOutOfRangeValues() throws IOException {
        Config config = load("combat-tag:\n  seconds: 999999999\n");
        assertEquals(10, config.getBetween("combat-tag.seconds", 0, 1000, 10));
        assertEquals(10, config.getBetween("combat-tag.seconds", 0, 999999999, 10) == 999999999 ? 10 : -1);
    }

    @Test
    void fractionalNumberAndWrongStringTypeLogWarnings() throws IOException {
        java.util.List<String> messages = new java.util.ArrayList<>();
        Logger capturing = Logger.getAnonymousLogger();
        capturing.setUseParentHandlers(false);
        capturing.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { messages.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        File file = new File(folder, "warn.yml");
        Files.writeString(file.toPath(), "playtime:\n  debt-ratio-seconds-per-minute: 0.5\nmessages:\n  board-on: [a, b]\n");
        Config config = Config.load(file, capturing);
        assertEquals(0, config.getLong("playtime.debt-ratio-seconds-per-minute"));
        assertEquals("&aSidebar on.", config.getString("messages.board-on"));
        assertTrue(messages.stream().anyMatch(m -> m.contains("whole number")), messages::toString);
        assertTrue(messages.stream().anyMatch(m -> m.contains("wrong kind of value")), messages::toString);
    }

    @Test
    void savedDataComesBackAndLeavesNoTemporaryFile() {
        File file = new File(folder, "data.yml");
        Map<String, Object> data = Map.of("on", Map.of("123", 5L, "name", "yes"));
        assertTrue(YamlStore.save(data, file, LOGGER));
        assertEquals(Map.of("on", Map.of("123", 5, "name", "yes")), YamlStore.load(file, LOGGER));
        assertArrayEquals(new String[]{"data.yml"}, folder.list());
    }
}
