package org.SSoggy.SSoggyPvP.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimeUtilTest {

    @Test
    void testPlainSeconds() {
        assertEquals(0, TimeUtil.parseDuration("0"));
        assertEquals(300, TimeUtil.parseDuration("300"));
        assertEquals(300, TimeUtil.parseDuration(" 300 "));
    }

    @Test
    void testSuffixedValues() {
        assertEquals(90, TimeUtil.parseDuration("90s"));
        assertEquals(300, TimeUtil.parseDuration("5m"));
        assertEquals(7200, TimeUtil.parseDuration("2h"));
        assertEquals(172800, TimeUtil.parseDuration("2d"));
        assertEquals(300, TimeUtil.parseDuration("5M")); // case-insensitive
    }

    @Test
    void testCombinedDurations() {
        assertEquals(5400, TimeUtil.parseDuration("1h30m"));
        assertEquals(90061, TimeUtil.parseDuration("1d1h1m1s"));
        assertEquals(3600, TimeUtil.parseDuration("60m"));
    }

    @Test
    void testInvalidInput() {
        assertEquals(-1, TimeUtil.parseDuration(null));
        assertEquals(-1, TimeUtil.parseDuration(""));
        assertEquals(-1, TimeUtil.parseDuration("   "));
        assertEquals(-1, TimeUtil.parseDuration("abc"));
        assertEquals(-1, TimeUtil.parseDuration("10x"));
        assertEquals(3630, TimeUtil.parseDuration("1h30")); // bare trailing number counts as seconds
        assertEquals(-1, TimeUtil.parseDuration("-5"));
        assertEquals(-1, TimeUtil.parseDuration("1h-30m"));
    }

    @Test
    void testOverflowGuard() {
        assertEquals(-1, TimeUtil.parseDuration("99999999999999999999d"));
        assertEquals(-1, TimeUtil.parseDuration("9223372036854775807s1s")); // addition overflow
        assertEquals(Long.MAX_VALUE, TimeUtil.parseDuration("9223372036854775807s0s")); // boundary stays valid
        assertEquals(-1, TimeUtil.parseDuration("9223372036854775807h")); // multiplication overflow
    }
}
