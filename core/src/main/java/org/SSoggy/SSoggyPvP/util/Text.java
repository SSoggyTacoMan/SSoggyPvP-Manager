package org.SSoggy.SSoggyPvP.util;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Text {

    private static final Pattern AMPERSAND_CODE = Pattern.compile("&([0-9A-Fa-fK-Ok-oRr])");
    private static final Pattern SECTION_CODE = Pattern.compile("§.");

    private Text() {}

    /** Turns {@code &a} into the § code the game understands. */
    public static String color(String text) {
        return AMPERSAND_CODE.matcher(text).replaceAll("§$1");
    }

    public static String stripColor(String text) {
        return SECTION_CODE.matcher(text).replaceAll("");
    }

    /** Formats seconds as "1h 20m 5s". */
    public static String time(long totalSeconds) {
        if (totalSeconds <= 0) return "0s";
        long hours = totalSeconds / 3600;
        long minutes = totalSeconds % 3600 / 60;
        return (hours > 0 ? hours + "h " : "") + (minutes > 0 ? minutes + "m " : "") + totalSeconds % 60 + "s";
    }

    /** Keeps the options that start with what has been typed so far, ignoring case. */
    public static List<String> complete(String typed, Collection<String> options) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
