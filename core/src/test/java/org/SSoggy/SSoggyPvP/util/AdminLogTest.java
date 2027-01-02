package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.List;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AdminLogTest {

    @TempDir
    File folder;

    private AdminLog log(File file) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return new AdminLog(file, logger);
    }

    @Test
    void addCreatesParentDirectoriesAndAppendsEntries() {
        File file = new File(folder, "nested/admin.log");
        AdminLog log = log(file);

        log.add("Alice", "event truce 5m");
        log.add("Bob", "zone create arena");

        List<String> entries = log.last(5);
        assertEquals(2, entries.size());
        assertTrue(entries.get(0).matches(
                "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} Alice: event truce 5m"));
        assertTrue(entries.get(1).matches(
                "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} Bob: zone create arena"));
        assertEquals(entries.subList(1, 2), log.last(1));
    }

    @Test
    void lastReturnsNewestEntriesOldestFirst() throws IOException {
        File file = new File(folder, "admin.log");
        Files.writeString(file.toPath(), "first\nsecond\nthird\n");
        AdminLog log = log(file);

        assertEquals(List.of("second", "third"), log.last(2));
        assertEquals(List.of("first", "second", "third"), log.last(20));
        assertEquals(List.of(), log.last(0));
        assertEquals(List.of(), log.last(-3));
    }

    @Test
    void missingLogAndNonPositiveCountsReturnEmpty() {
        AdminLog log = log(new File(folder, "missing.log"));

        assertEquals(List.of(), log.last(1));
        assertEquals(List.of(), log.last(0));
        assertEquals(List.of(), log.last(-1));
    }

    @Test
    void largeLogIsRotatedBeforeANewEntryIsAppended() throws IOException {
        File file = new File(folder, "admin.log");
        try (RandomAccessFile large = new RandomAccessFile(file, "rw")) {
            large.setLength(1_048_577L);
        }
        AdminLog log = log(file);

        log.add("Admin", "after rotation");

        File backup = new File(folder, "admin.log.1");
        assertTrue(backup.isFile());
        assertEquals(1_048_577L, backup.length());
        List<String> entries = log.last(1);
        assertEquals(1, entries.size());
        assertTrue(entries.get(0).endsWith(" Admin: after rotation"));
    }
}
