package org.SSoggy.SSoggyPvP.docs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Generates the config reference table directly from config.yml and writes it
 * between the AUTO-GENERATED markers in README.md and docs/configuration.md.
 * Plain Java (no Bukkit dependencies) so tools/generate-config-docs.sh can run it
 * with just target/test-classes on the classpath.
 */
public final class ConfigDocsGenerator {

    public static final String BEGIN_MARKER = "<!-- BEGIN AUTO-GENERATED CONFIG REFERENCE -->";
    public static final String END_MARKER = "<!-- END AUTO-GENERATED CONFIG REFERENCE -->";
    public static final List<String> TARGET_FILES = List.of("README.md", "docs/configuration.md");

    public record Entry(String key, String value, String description) {}

    private ConfigDocsGenerator() {}

    public static void main(String[] args) throws IOException {
        Path root = Paths.get(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        String block = buildReference(root.resolve("src/main/resources/config.yml"));
        for (String target : TARGET_FILES) {
            Path file = root.resolve(target);
            String existing = Files.readString(file, StandardCharsets.UTF_8);
            String updated = replaceBlock(file, existing, block);
            Files.writeString(file, updated, StandardCharsets.UTF_8);
            System.out.println("Updated " + target);
        }
    }

    public static String buildReference(Path configPath) throws IOException {
        List<String> lines = Files.readAllLines(configPath, StandardCharsets.UTF_8);
        List<Entry> entries = parseEntries(lines);
        StringBuilder out = new StringBuilder();
        out.append(BEGIN_MARKER).append('\n');
        out.append("<!-- Generated from src/main/resources/config.yml by tools/generate-config-docs.sh; do not edit by hand. -->\n");
        out.append("| Key | Default | Description |\n");
        out.append("| --- | --- | --- |\n");
        for (Entry entry : entries) {
            out.append("| `").append(escapeCell(entry.key())).append("` | `")
                    .append(escapeCell(entry.value())).append("` | ")
                    .append(escapeCell(entry.description().isEmpty() ? "—" : entry.description()))
                    .append(" |\n");
        }
        out.append(END_MARKER);
        return out.toString();
    }

    public static List<Entry> parseEntries(List<String> lines) {
        record Frame(int indent, String path, String description) {}
        List<Entry> entries = new ArrayList<>();
        List<String> pendingComments = new ArrayList<>();
        Deque<Frame> stack = new ArrayDeque<>();

        for (String raw : lines) {
            if (raw.isBlank()) {
                pendingComments.clear();
                continue;
            }
            String trimmed = raw.stripLeading();
            int indent = raw.length() - trimmed.length();
            if (trimmed.startsWith("#")) {
                String comment = trimmed.substring(1).trim();
                if (!comment.isEmpty()) pendingComments.add(comment);
                continue;
            }
            int colon = trimmed.indexOf(':');
            if (colon <= 0 || trimmed.startsWith("-")) {
                pendingComments.clear();
                continue;
            }
            String key = trimmed.substring(0, colon).trim();
            String rest = trimmed.substring(colon + 1);
            String[] split = splitValueAndComment(rest);
            String value = split[0];
            String inlineComment = split[1];

            while (!stack.isEmpty() && stack.peek().indent >= indent) {
                stack.pop();
            }
            String parentPath = stack.isEmpty() ? "" : stack.peek().path;
            String fullPath = parentPath.isEmpty() ? key : parentPath + "." + key;
            String parentDescription = stack.isEmpty() ? "" : stack.peek().description;
            String ownDescription = String.join(" ", pendingComments);
            pendingComments.clear();

            String description = !ownDescription.isEmpty() ? ownDescription : parentDescription;
            if (inlineComment != null && !inlineComment.isEmpty()) {
                description = description.isEmpty() ? inlineComment : description + " " + inlineComment;
            }

            if (value.isEmpty()) {
                entries.add(new Entry(fullPath, "{ }", description));
            } else {
                entries.add(new Entry(fullPath, value, description));
            }
            stack.push(new Frame(indent, fullPath, description));
        }
        return entries;
    }

    public static String replaceBlock(Path file, String content, String block) {
        int begin = content.indexOf(BEGIN_MARKER);
        int end = content.indexOf(END_MARKER);
        if (begin < 0 || end < 0 || end < begin) {
            throw new IllegalStateException("Missing AUTO-GENERATED config reference markers in " + file);
        }
        return content.substring(0, begin) + block + content.substring(end + END_MARKER.length());
    }

    public static String extractBlock(Path file, String content) {
        int begin = content.indexOf(BEGIN_MARKER);
        int end = content.indexOf(END_MARKER);
        if (begin < 0 || end < 0 || end < begin) return null;
        return content.substring(begin, end + END_MARKER.length());
    }

    private static String[] splitValueAndComment(String rest) {
        boolean single = false;
        boolean dbl = false;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '\'' && !dbl) single = !single;
            else if (c == '"' && !single) dbl = !dbl;
            else if (c == '#' && !single && !dbl && (i == 0 || Character.isWhitespace(rest.charAt(i - 1)))) {
                String value = rest.substring(0, i).strip();
                String comment = rest.substring(i + 1).strip();
                return new String[]{value, comment};
            }
        }
        return new String[]{rest.strip(), null};
    }

    private static String escapeCell(String text) {
        if (text == null) return "";
        return text.replace("|", "\\|").replace("\r", " ").replace("\n", " ");
    }
}
