package org.SSoggy.SSoggyPvP.util;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class CommandUtil {

    private CommandUtil() {}

    /** Keeps the options that start with what has been typed so far, ignoring case. */
    public static List<String> complete(String typed, Collection<String> options) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
