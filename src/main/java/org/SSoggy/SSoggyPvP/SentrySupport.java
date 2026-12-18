package org.SSoggy.SSoggyPvP;

import io.sentry.Sentry;
import java.util.logging.Logger;

/** Optional Sentry reporting, enabled when SENTRY_DSN is set in the server environment. */
final class SentrySupport {
    private static final String DEFAULT_ENVIRONMENT = "production";
    private static final double DEFAULT_PRODUCTION_RATE = 0.1;
    private static final double DEFAULT_LOCAL_RATE = 1.0;
    private static boolean initialized;

    private SentrySupport() {}

    static void init(Logger logger, String version) {
        String dsn = System.getenv("SENTRY_DSN");
        if (dsn == null || dsn.isBlank()) return;
        String environment = envOrDefault("SENTRY_ENVIRONMENT", DEFAULT_ENVIRONMENT);
        boolean local = isLocal(environment);
        double sampleRate = parseRate(envOrDefault("SENTRY_TRACES_SAMPLE_RATE", ""), local ? DEFAULT_LOCAL_RATE : DEFAULT_PRODUCTION_RATE);
        try {
            Sentry.init(options -> {
                options.setDsn(dsn.trim());
                options.setEnvironment(environment);
                options.setRelease("ssoggypvp@" + version);
                options.setTracesSampleRate(sampleRate);
                options.getDataCollection().forceDataCollection();
                options.getDataCollection().setUserInfo(false);
                options.getLogs().setEnabled(true);
            });
            initialized = true;
        } catch (RuntimeException e) {
            logger.warning("Sentry could not be initialized: " + e.getMessage());
        }
    }

    static void close() {
        if (!initialized) return;
        Sentry.close();
        initialized = false;
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static boolean isLocal(String environment) {
        String e = environment.toLowerCase(java.util.Locale.ROOT);
        return e.equals("development") || e.equals("dev") || e.equals("local") || e.equals("test");
    }

    private static double parseRate(String raw, double fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            double rate = Double.parseDouble(raw);
            return rate >= 0.0 && rate <= 1.0 ? rate : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
