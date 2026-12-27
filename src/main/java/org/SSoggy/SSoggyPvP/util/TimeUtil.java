package org.SSoggy.SSoggyPvP.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {

    private static final Pattern SECONDS = Pattern.compile("\\d{1,18}");
    private static final Pattern PART = Pattern.compile("\\G(\\d{1,12})([smhd]|$)");
    private static final long MAX_SECONDS = 3650L * 86400;

    private TimeUtil() {}

    /**
     * Parses plain seconds ("300") or suffixed parts ("90s", "20m", "1h30m", "2d4h") into seconds.
     * A bare last number counts as seconds: "1h30" is an hour and 30 seconds.
     * Returns -1 when the input is invalid or longer than ten years.
     */
    public static long parseDuration(String input) {
        if (input == null) return -1;
        String text = input.trim().toLowerCase(Locale.ROOT);
        if (SECONDS.matcher(text).matches()) {
            long seconds = Long.parseLong(text);
            return seconds > MAX_SECONDS ? -1 : seconds;
        }

        Matcher part = PART.matcher(text);
        long total = 0;
        int end = 0;
        while (part.find()) {
            total += Long.parseLong(part.group(1)) * switch (part.group(2)) {
                case "m" -> 60L;
                case "h" -> 3600L;
                case "d" -> 86400L;
                default -> 1L;
            };
            if (total > MAX_SECONDS) return -1;
            end = part.end();
        }
        return end > 0 && end == text.length() ? total : -1;
    }
}
