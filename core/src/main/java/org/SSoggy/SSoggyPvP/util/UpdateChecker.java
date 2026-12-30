package org.SSoggy.SSoggyPvP.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.SSoggy.SSoggyPvP.platform.Platform;

/** Asks GitHub once whether there is a newer release. */
public final class UpdateChecker {

    private static final String DOWNLOAD_URL =
            "https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest";
    private static final Pattern TAG_NAME = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NUMBER = Pattern.compile("\\d{1,9}");

    private final Platform platform;
    private String apiUrl = "https://api.github.com/repos/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest";
    private volatile String latestVersion;
    private volatile boolean stopped;
    private final AtomicBoolean started = new AtomicBoolean();

    public UpdateChecker(Platform platform) {
        this.platform = platform;
    }

    void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    /** The newer version, or null when there is none or it is not known yet. */
    public String latest() {
        return latestVersion;
    }

    /**
     * Checks in the background. The check gets a thread of its own because it can hang for minutes when the
     * server has no internet access, and must not hold up saving or the server's shutdown meanwhile.
     */
    public void start() {
        if (!started.compareAndSet(false, true)) return;
        Thread thread = new Thread(this::check, "SSoggyPvP update check");
        thread.setDaemon(true);
        thread.start();
    }

    /** Ignores the answer if it is still on its way. */
    public void stop() {
        stopped = true;
    }

    /** Blocks while waiting for the answer. */
    void check() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(apiUrl).toURL().openConnection();
            connection.setRequestProperty("Accept", "application/vnd.github.v3+json");
            connection.setRequestProperty("User-Agent", "SSoggyPvP-Manager/" + platform.version());
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            if (connection.getResponseCode() != 200) return;

            String json;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                json = reader.lines().collect(Collectors.joining());
            }
            if (stopped) return;
            String remote = extractVersion(json);
            if (remote != null && isNewer(remote, platform.version())) {
                latestVersion = remote;
                platform.logger().log(Level.INFO, "Version {0} is available (you are on {1}): {2}",
                        new Object[]{remote, platform.version(), DOWNLOAD_URL});
            }
        } catch (IOException | UncheckedIOException e) {
            if (!stopped) platform.logger().log(Level.FINE, "Update check failed", e);
        } finally {
            if (connection != null) connection.disconnect();
        }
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
