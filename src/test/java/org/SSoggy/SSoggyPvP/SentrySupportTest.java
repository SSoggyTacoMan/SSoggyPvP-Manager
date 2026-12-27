package org.SSoggy.SSoggyPvP;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SentrySupportTest {

    @Test
    void reportsOnlyExceptionsThatInvolveThisPlugin() {
        RuntimeException ours = new RuntimeException("thrown in our package");
        RuntimeException theirs = new RuntimeException("another plugin");
        theirs.setStackTrace(new StackTraceElement[]{new StackTraceElement("com.example.Other", "run", "Other.java", 1)});
        RuntimeException wrapped = new RuntimeException("event dispatch", ours);
        wrapped.setStackTrace(theirs.getStackTrace());

        assertTrue(SentrySupport.isOurs(ours));
        assertTrue(SentrySupport.isOurs(wrapped));
        assertFalse(SentrySupport.isOurs(theirs));
        assertFalse(SentrySupport.isOurs(null));
    }
}
