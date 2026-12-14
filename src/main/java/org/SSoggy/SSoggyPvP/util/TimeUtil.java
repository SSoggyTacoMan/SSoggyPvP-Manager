package org.SSoggy.SSoggyPvP.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {

    private TimeUtil() {}

    private static final Pattern PART = Pattern.compile("(\\d+)([smhd]?)", Pattern.CASE_INSENSITIVE);

    /**
     * Parses a duration string into seconds.
     *
     * Accepts plain seconds ("300"), a single suffixed value ("90s", "5m", "2h", "1d")
     * or combinations ("1h30m", "2d4h"). Returns -1 when the input is invalid or negative.
     */
    public static long parseDuration(String input) {
        if (input == null) return -1;
        String s = input.trim().toLowerCase();
        if (s.isEmpty()) return -1;

        // plain number = seconds
        if (s.matches("\\d+")) {
            return parseSeconds(s);
        }

        Matcher matcher = PART.matcher(s);
        long total = 0;
        int consumed = 0;
        while (matcher.find()) {
            if (matcher.start() != consumed) return -1; // gap / invalid chars between parts
            consumed = matcher.end();
            long value;
            try {
                value = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException e) {
                return -1;
            }
            long multiplier = switch (matcher.group(2)) {
                case "" -> 1L;
                case "s" -> 1L;
                case "m" -> 60L;
                case "h" -> 3600L;
                case "d" -> 86400L;
                default -> -1L;
            };
            if (multiplier < 0) return -1;
            try {
                total = Math.addExact(total, Math.multiplyExact(value, multiplier));
            } catch (ArithmeticException e) {
                return -1; // overflow
            }
        }
        if (consumed != s.length() || consumed == 0) return -1;
        return total;
    }

    private static long parseSeconds(String digits) {
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
