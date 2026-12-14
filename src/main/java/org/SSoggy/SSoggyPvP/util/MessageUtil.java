package org.SSoggy.SSoggyPvP.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

public final class MessageUtil {

    private static final Pattern PLACEHOLDER = Pattern.compile("%[A-Za-z0-9_-]+%");

    private MessageUtil() {}

    public static void send(CommandSender sender, String message) {
        if (message == null || message.isEmpty()) return;
        sender.sendMessage(colorize(message));
    }

    public static String colorize(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static void sendActionBar(Player player, String message) {
        if (message == null || message.isEmpty()) return;
        String colored = ChatColor.translateAlternateColorCodes('&', message);
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(colored));
    }

    /**
     * Replaces %name% placeholders in a single pass. Inserted values are sanitized so
     * untrusted text (player names, world names) cannot inject color codes or another
     * placeholder that would be expanded in a second pass.
     */
    public static String applyPlaceholders(String template, Map<String, String> placeholders) {
        if (template == null) return null;
        if (placeholders == null || placeholders.isEmpty()) return template;
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder(template.length());
        while (matcher.find()) {
            String key = matcher.group();
            String value = placeholders.get(key);
            if (value == null) {
                matcher.appendReplacement(out, Matcher.quoteReplacement(key));
            } else {
                matcher.appendReplacement(out, Matcher.quoteReplacement(sanitizePlaceholderValue(value)));
            }
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static final Pattern COLOR_CODE = Pattern.compile("(?i)[\u00A7&][0-9a-fk-orx]");

    /** Strips color-code prefixes and stray markers so a dynamic value cannot change message formatting. */
    public static String sanitizePlaceholderValue(String value) {
        if (value == null) return "";
        String stripped = COLOR_CODE.matcher(value).replaceAll("");
        return stripped.replace("\u00A7", "").replace("&", "");
    }

    public static String formatTime(long totalSeconds) {
        if (totalSeconds <= 0) return "0s";
        long hours   = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (hours > 0)   sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        sb.append(seconds).append("s");
        return sb.toString().trim();
    }
}
