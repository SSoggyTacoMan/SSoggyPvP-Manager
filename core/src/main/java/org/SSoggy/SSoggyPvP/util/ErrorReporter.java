package org.SSoggy.SSoggyPvP.util;

import java.util.logging.Level;
import java.util.logging.Logger;

import io.sentry.Sentry;

/** Opt-in error reporting: does nothing unless the server owner sets SENTRY_DSN in the environment. */
public final class ErrorReporter {

    private static final String OWN_PACKAGE = "org.SSoggy.SSoggyPvP.";
    private static final int MAX_CAUSES = 20;

    private static volatile boolean active;

    private ErrorReporter() {}

    /** {@code platform} is a short name such as "bukkit" or "fabric". */
    public static void start(Logger logger, String platform, String version) {
        String dsn = System.getenv("SENTRY_DSN");
        if (dsn == null || dsn.isBlank()) return;
        String environment = System.getenv("SENTRY_ENVIRONMENT");
        try {
            Sentry.init(options -> {
                options.setDsn(dsn.trim());
                options.setEnvironment(environment == null || environment.isBlank() ? "production" : environment.trim());
                options.setRelease("ssoggypvp-" + platform + "@" + version);
                // the server's hostname and other plugins' crashes are none of our business
                options.setAttachServerName(false);
                options.setEnableUncaughtExceptionHandler(false);
            });
            active = true;
            logger.info("Sentry error reporting is on (SENTRY_DSN is set).");
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "Sentry could not be initialized", e);
        }
    }

    public static boolean isActive() {
        return active;
    }

    /** Sends the exception if this plugin's code was involved in it. */
    public static void report(Throwable thrown) {
        if (active && isOurs(thrown)) Sentry.captureException(thrown);
    }

    public static void stop() {
        if (!active) return;
        active = false;
        Sentry.close();
    }

    /** True when this plugin's code appears anywhere in the exception or its causes. */
    static boolean isOurs(Throwable thrown) {
        Throwable current = thrown;
        for (int depth = 0; current != null && depth < MAX_CAUSES; depth++, current = current.getCause()) {
            for (StackTraceElement frame : current.getStackTrace()) {
                if (frame.getClassName().startsWith(OWN_PACKAGE)) return true;
            }
        }
        return false;
    }
}
