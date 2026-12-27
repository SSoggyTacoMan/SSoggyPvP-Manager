package org.SSoggy.SSoggyPvP;

import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import io.sentry.Sentry;

/** Opt-in error reporting: does nothing unless the server owner sets SENTRY_DSN in the environment. */
final class SentrySupport {

    private static final String OWN_PACKAGE = SentrySupport.class.getPackageName();
    private static final int MAX_CAUSES = 20;

    private static Logger watchedLogger;
    private static Handler handler;

    private SentrySupport() {}

    /** Watches the server log, where Bukkit reports exceptions from events, commands and tasks. */
    static void init(Logger serverLogger, Logger pluginLogger, String version) {
        String dsn = System.getenv("SENTRY_DSN");
        if (dsn == null || dsn.isBlank()) return;
        String environment = System.getenv("SENTRY_ENVIRONMENT");
        try {
            Sentry.init(options -> {
                options.setDsn(dsn.trim());
                options.setEnvironment(environment == null || environment.isBlank() ? "production" : environment.trim());
                options.setRelease("ssoggypvp@" + version);
                // the server's hostname and other plugins' crashes are none of our business
                options.setAttachServerName(false);
                options.setEnableUncaughtExceptionHandler(false);
            });
        } catch (RuntimeException e) {
            pluginLogger.log(Level.WARNING, "Sentry could not be initialized", e);
            return;
        }
        handler = new Handler() {
            @Override
            public void publish(LogRecord entry) {
                if (entry.getLevel().intValue() >= Level.WARNING.intValue() && isOurs(entry.getThrown())) {
                    Sentry.captureException(entry.getThrown());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        watchedLogger = serverLogger;
        watchedLogger.addHandler(handler);
        pluginLogger.info("Sentry error reporting is on (SENTRY_DSN is set).");
    }

    static void close() {
        if (handler == null) return;
        watchedLogger.removeHandler(handler);
        handler = null;
        watchedLogger = null;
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
