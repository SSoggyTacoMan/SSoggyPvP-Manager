package org.SSoggy.SSoggyPvP.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class YamlStoreTest {

    @TempDir
    File folder;

    private Logger logger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    @Test
    void parseConvertsNestedKeysAndHandlesEmptyInput() {
        Map<String, Object> parsed = YamlStore.parse("123:\n  true: value\nitems:\n  - one\n");

        assertEquals("value", YamlStore.section(parsed, "123").get("true"));
        assertEquals(List.of("one"), parsed.get("items"));
        assertEquals(Map.of(), YamlStore.parse(""));
    }

    @Test
    void sectionReturnsEmptyForMissingOrNonMapValues() {
        Map<String, Object> nested = Map.of("enabled", true);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nested", nested);
        map.put("list", List.of("x"));
        map.put("text", "value");

        assertEquals(nested, YamlStore.section(map, "nested"));
        assertEquals(Map.of(), YamlStore.section(map, "missing"));
        assertEquals(Map.of(), YamlStore.section(map, "list"));
        assertEquals(Map.of(), YamlStore.section(map, "text"));
    }

    @Test
    void loadMissingFileReturnsEmptyMap() {
        File file = new File(folder, "missing/data.yml");

        assertEquals(Map.of(), YamlStore.load(file, logger()));
        assertFalse(file.exists());
    }

    @Test
    void brokenFileIsPreservedAndBackedUp() throws IOException {
        File file = new File(folder, "data.yml");
        String broken = "just text";
        Files.writeString(file.toPath(), broken);

        assertNull(YamlStore.load(file, logger()));
        assertEquals(broken, Files.readString(file.toPath()));
        File[] backups = folder.listFiles((dir, name) -> name.startsWith("data.yml.broken-"));
        assertNotNull(backups);
        assertEquals(1, backups.length);
        assertEquals(broken, Files.readString(backups[0].toPath()));
    }

    @Test
    void saveThenLoadRoundTripsNestedDataWithoutTempFile() {
        File file = new File(folder, "nested/data.yml");
        Map<String, Object> data = Map.of("players", Map.of("123",
                Map.of("name", "yes", "playtime", 5L)));
        Map<String, Object> expected = Map.of("players", Map.of("123",
                Map.of("name", "yes", "playtime", 5)));

        assertTrue(YamlStore.save(data, file, logger()));
        assertEquals(expected, YamlStore.load(file, logger()));
        assertFalse(Files.exists(new File(folder, "nested/data.yml.tmp").toPath()));
    }

    @Test
    void saveFailureReturnsFalseWithoutReplacingTheParent() throws IOException {
        File parent = new File(folder, "blocked");
        Files.writeString(parent.toPath(), "keep");
        File target = new File(parent, "data.yml");

        assertFalse(YamlStore.save(Map.of("a", 1), target, logger()));
        assertEquals("keep", Files.readString(parent.toPath()));
        assertFalse(Files.exists(new File(parent, "data.yml.tmp").toPath()));
    }
}
