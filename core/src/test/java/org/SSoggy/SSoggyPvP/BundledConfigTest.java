package org.SSoggy.SSoggyPvP;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import org.SSoggy.SSoggyPvP.config.Config;
import org.SSoggy.SSoggyPvP.model.PvPState;

import static org.junit.jupiter.api.Assertions.*;

/** The code has no fallback texts of its own, so every key it reads must exist in the bundled config. */
class BundledConfigTest {

    private static final Pattern FULL_KEY = Pattern.compile(
            "\"((?:messages|status|stats|gui|playtime|titles|sounds|scoreboard|zone-[a-z-]+|event-bossbar|kill-feed|combat-tag)\\.[a-z.-]+[a-z])\"");
    /** Calls such as core.message(player, on ? "a" : "b", ...). */
    private static final Pattern SHORT_KEY = Pattern.compile("core\\.(message|actionBar|broadcast|sound|title)\\(([^;]*);");
    private static final Pattern QUOTED = Pattern.compile("\"([a-z][a-z0-9-]*)\"");
    private static final Set<String> LEGACY = Set.of("playtime.hours-per-cycle", "playtime.forced-minutes");

    private final Config config = Config.defaults(Logger.getAnonymousLogger());

    private boolean exists(String key) {
        int dot = key.lastIndexOf('.');
        return config.keys(key.substring(0, dot)).contains(key.substring(dot + 1));
    }

    @Test
    void everyKeyUsedInTheCodeIsInTheConfig() throws IOException {
        Set<String> missing = new TreeSet<>();
        int found = 0;
        try (Stream<Path> files = Stream.of("../core", "../bukkit", "../mod").map(module -> Path.of(module, "src/main/java"))
                .flatMap(BundledConfigTest::walk)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                Matcher full = FULL_KEY.matcher(source);
                while (full.find()) {
                    found++;
                    if (!exists(full.group(1)) && !LEGACY.contains(full.group(1))) missing.add(full.group(1));
                }
                Matcher calls = SHORT_KEY.matcher(source);
                while (calls.find()) {
                    String section = switch (calls.group(1)) {
                        case "sound" -> "sounds.";
                        case "title" -> "titles.";
                        default -> "messages.";
                    };
                    Matcher keys = QUOTED.matcher(calls.group(2));
                    while (keys.find()) {
                        found++;
                        if (!exists(section + keys.group(1))) missing.add(section + keys.group(1));
                    }
                }
            }
        }
        for (String zone : List.of("zone", "safe-zone")) { // these keys are put together in ZoneTracker
            for (String key : List.of("messages.%s-enter", "messages.%s-enter-actionbar", "messages.%s-exit",
                    "messages.%s-exit-actionbar", "sounds.%s-enter", "sounds.%s-exit", "titles.%s-enter")) {
                if (!exists(key.formatted(zone))) missing.add(key.formatted(zone));
            }
        }
        assertEquals(Set.of(), missing);
        assertTrue(found > 100, "the patterns should still match the code, found " + found);
    }

    private static Stream<Path> walk(Path folder) {
        try {
            return Files.walk(folder);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void docsShowTheSameConfig() throws IOException {
        String docs = Files.readString(Path.of("../docs/configuration.md"));
        String config = Files.readString(Path.of("src/main/resources/ssoggypvp/config.yml"));
        assertTrue(docs.contains("```yaml\n" + config.strip() + "\n```"), "copy config.yml into docs/configuration.md");
    }

    @Test
    void everyReasonHasWords() {
        for (PvPState.Reason reason : PvPState.Reason.values()) {
            if (reason != PvPState.Reason.TOGGLE) assertFalse(config.text(reason.messageKey).isEmpty(), reason.name());
        }
    }

    @Test
    void onAndOffSurviveYamlBooleans() {
        assertEquals("§aon", config.text("status.on"));
        assertEquals("§coff", config.text("status.off"));
    }
}
