package org.SSoggy.SSoggyPvP.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import org.SSoggy.SSoggyPvP.PvPTogglePlugin;

public class UpdateChecker implements Listener {

    private static final String DOWNLOAD_URL =
            "https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest";
    private static final Pattern TAG_NAME = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NUMBER = Pattern.compile("\\d{1,9}");

    private final PvPTogglePlugin plugin;
    private String apiUrl = "https://api.github.com/repos/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest";
    private volatile String latestVersion;

    public UpdateChecker(PvPTogglePlugin plugin) {
        this.plugin = plugin;
    }

    void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    String getLatestVersion() {
        return latestVersion;
    }

    public void check() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) URI.create(apiUrl).toURL().openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept", "application/vnd.github.v3+json");
                connection.setRequestProperty("User-Agent", "SSoggyPvP-Manager/" + plugin.getDescription().getVersion());
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                if (connection.getResponseCode() != 200) return;

                String json;
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    json = reader.lines().collect(Collectors.joining());
                }
                String remote = extractVersion(json);
                String current = plugin.getDescription().getVersion();
                if (remote != null && isNewer(remote, current)) {
                    latestVersion = remote;
                    plugin.getLogger().log(Level.INFO, "Version {0} is available (you are on {1}): {2}",
                            new Object[]{remote, current, DOWNLOAD_URL});
                }
            } catch (IOException | UncheckedIOException e) {
                plugin.getLogger().log(Level.FINE, "Update check failed", e);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (latestVersion == null) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("pvptoggle.admin")) return;

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                MessageUtil.send(player, ConfigUtil.getMessage(plugin.getConfig(), "messages.update-available",
                        "%latest%", latestVersion, "%current%", plugin.getDescription().getVersion()));
            }
        }, 60L);
    }

    /** Returns the release tag without its prefix: both "v2.3.0" and "v.2.3.0" give "2.3.0". */
    static String extractVersion(String json) {
        Matcher tag = TAG_NAME.matcher(json);
        if (!tag.find()) return null;
        String version = tag.group(1).replaceFirst("^\\D+", "");
        return version.isEmpty() ? null : version;
    }

    static boolean isNewer(String remote, String current) {
        int[] remoteParts = numbers(remote);
        int[] currentParts = numbers(current);
        for (int i = 0; i < Math.max(remoteParts.length, currentParts.length); i++) {
            int remotePart = i < remoteParts.length ? remoteParts[i] : 0;
            int currentPart = i < currentParts.length ? currentParts[i] : 0;
            if (remotePart != currentPart) return remotePart > currentPart;
        }
        return isPrerelease(current) && !isPrerelease(remote);
    }

    private static boolean isPrerelease(String version) {
        return version.split("\\+", 2)[0].contains("-");
    }

    /** "2.3.0-beta.1" gives {2, 3, 0}. */
    private static int[] numbers(String version) {
        return NUMBER.matcher(version.split("[-+]", 2)[0]).results()
                .mapToInt(match -> Integer.parseInt(match.group())).toArray();
    }
}
