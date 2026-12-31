package org.SSoggy.SSoggyPvP.util;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {

    @Test
    void colorConvertsRecognizedCodesAndLeavesUnknownOnes() {
        assertEquals("§A§k§o§R", Text.color("&A&k&o&R"));
        assertEquals("Keep &x, &, and &z", Text.color("Keep &x, &, and &z"));
    }

    @Test
    void stripColorRemovesSectionCodesOnly() {
        assertEquals("Hi there", Text.stripColor("§aHi §lthere"));
        assertEquals("100% &a", Text.stripColor("100% &a"));
    }

    @Test
    void timeFormatsUnitsAndRetainsZeroSeconds() {
        assertEquals("0s", Text.time(0));
        assertEquals("0s", Text.time(-1));
        assertEquals("1s", Text.time(1));
        assertEquals("59s", Text.time(59));
        assertEquals("1m 0s", Text.time(60));
        assertEquals("1m 1s", Text.time(61));
        assertEquals("59m 59s", Text.time(3599));
        assertEquals("1h 0s", Text.time(3600));
        assertEquals("1h 1m 1s", Text.time(3661));
    }

    @Test
    void completeMatchesCaseInsensitivelyAndKeepsOptionOrder() {
        List<String> options = List.of("on", "off", "zone", "ONLY");
        assertEquals(List.of("on", "off", "ONLY"), Text.complete("o", options));
        assertEquals(options, Text.complete("", options));
        assertEquals(List.of(), Text.complete("x", options));
    }
}
