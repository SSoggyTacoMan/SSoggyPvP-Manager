package org.SSoggy.SSoggyPvP.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErrorReporterTest {

    private static RuntimeException external(String message, Throwable cause) {
        RuntimeException exception = new RuntimeException(message, cause);
        exception.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("com.example.Other", "run", "Other.java", 1)
        });
        return exception;
    }

    private static RuntimeException plugin(Throwable cause) {
        RuntimeException exception = new RuntimeException("plugin failure", cause);
        exception.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("org.SSoggy.SSoggyPvP.util.Text", "color", "Text.java", 16)
        });
        return exception;
    }

    @Test
    void findsPluginFrameInNestedCauses() {
        RuntimeException thrown = external("wrapper", external("middle", plugin(null)));

        assertTrue(ErrorReporter.isOurs(thrown));
    }

    @Test
    void ignoresOtherPluginsAndNull() {
        assertFalse(ErrorReporter.isOurs(external("wrapper", external("cause", null))));
        assertFalse(ErrorReporter.isOurs(null));
    }

    @Test
    void causeInspectionStopsAtTwentyThrowables() {
        Throwable atLimit = plugin(null);
        for (int depth = 1; depth < 20; depth++) {
            atLimit = external("wrapper", atLimit);
        }
        assertTrue(ErrorReporter.isOurs(atLimit));

        Throwable beyondLimit = plugin(null);
        for (int depth = 0; depth < 20; depth++) {
            beyondLimit = external("wrapper", beyondLimit);
        }
        assertFalse(ErrorReporter.isOurs(beyondLimit));
    }
}
