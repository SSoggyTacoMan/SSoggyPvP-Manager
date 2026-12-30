package org.SSoggy.SSoggyPvP.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SmallUtilsTest {

    @Test
    void time() {
        assertEquals("0s", Text.time(-5));
        assertEquals("1m 0s", Text.time(60));
        assertEquals("1h 0s", Text.time(3600));
        assertEquals("2h 15m 30s", Text.time(8130));
    }

    @Test
    void colors() {
        assertEquals("§aHi §lthere & you", Text.color("&aHi &lthere & you"));
        assertEquals("Hi", Text.stripColor("§a§lHi"));
    }

    @Test
    void reportsOnlyExceptionsThatInvolveThisPlugin() {
        RuntimeException ours = new RuntimeException("thrown in our package");
        RuntimeException theirs = new RuntimeException("another plugin");
        theirs.setStackTrace(new StackTraceElement[]{new StackTraceElement("com.example.Other", "run", "Other.java", 1)});
        RuntimeException wrapped = new RuntimeException("event dispatch", ours);
        wrapped.setStackTrace(theirs.getStackTrace());
        assertTrue(ErrorReporter.isOurs(ours));
        assertTrue(ErrorReporter.isOurs(wrapped));
        assertFalse(ErrorReporter.isOurs(theirs));
        assertFalse(ErrorReporter.isOurs(null));
    }

    @Test
    void adminLogZeroOrNegativeCountReturnsEmpty(@org.junit.jupiter.api.io.TempDir java.io.File folder) {
        AdminLog log = new AdminLog(new java.io.File(folder, "admin.log"), java.util.logging.Logger.getAnonymousLogger());
        log.add("Admin", "event truce 5m");
        assertEquals(1, log.last(1).size());
        assertEquals(java.util.List.of(), log.last(0));
        assertEquals(java.util.List.of(), log.last(-3));
    }
}
