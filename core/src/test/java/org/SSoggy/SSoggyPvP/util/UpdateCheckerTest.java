package org.SSoggy.SSoggyPvP.util;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import org.SSoggy.SSoggyPvP.TestServer;

import static org.junit.jupiter.api.Assertions.*;

class UpdateCheckerTest {

    @TempDir
    File folder;
    private HttpServer github;
    private String answer;

    @BeforeEach
    void setUp() throws IOException {
        github = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        github.createContext("/latest", exchange -> {
            byte[] body = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        github.start();
    }

    @AfterEach
    void tearDown() {
        github.stop(0);
    }

    private String check(String response) {
        answer = response;
        UpdateChecker checker = new UpdateChecker(new TestServer(folder)); // version 2.3.0
        checker.setApiUrl("http://127.0.0.1:" + github.getAddress().getPort() + "/latest");
        checker.check();
        return checker.latest();
    }

    @Test
    void reportsOnlyNewerVersions() {
        assertEquals("9.0.0", check("{\"tag_name\":\"v9.0.0\"}"));
        assertNull(check("{\"tag_name\":\"v2.3.0\"}"));
        assertNull(check("not json"));
    }

    @Test
    @Timeout(20)
    void aHangingCheckHoldsNothingUp() throws InterruptedException {
        CountDownLatch asked = new CountDownLatch(1);
        CountDownLatch mayAnswer = new CountDownLatch(1);
        github.createContext("/slow", exchange -> {
            asked.countDown();
            try {
                mayAnswer.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        UpdateChecker checker = new UpdateChecker(new TestServer(folder));
        checker.setApiUrl("http://127.0.0.1:" + github.getAddress().getPort() + "/slow");
        try {
            checker.start(); // would block here if it ran on this thread
            assertTrue(asked.await(10, TimeUnit.SECONDS));
            Thread thread = Thread.getAllStackTraces().keySet().stream()
                    .filter(t -> t.getName().equals("SSoggyPvP update check")).findAny().orElseThrow();
            assertTrue(thread.isDaemon());
        } finally {
            checker.stop();
            mayAnswer.countDown();
        }
    }

    @Test
    void testExtractVersion() {
        assertEquals("1.2.3", UpdateChecker.extractVersion("{\"url\":\"foo\",\"tag_name\": \"v1.2.3\"}"));
        // the 2.2.0 release was tagged like this
        assertEquals("2.2.0", UpdateChecker.extractVersion("{\"tag_name\":\"v.2.2.0\"}"));
        assertNull(UpdateChecker.extractVersion("{\"tag_name\":\"latest\"}"));
        assertNull(UpdateChecker.extractVersion("{\"url\":\"foo\"}"));
    }

    @Test
    void testIsNewer() {
        assertTrue(UpdateChecker.isNewer("1.2.0", "1.1.0"));
        assertTrue(UpdateChecker.isNewer("1.2", "1.1.0"));
        assertTrue(UpdateChecker.isNewer("1.10.0", "1.9.9"));
        assertFalse(UpdateChecker.isNewer("1.1.0", "1.2.0"));
        assertFalse(UpdateChecker.isNewer("1.1", "1.1.0"));
        assertFalse(UpdateChecker.isNewer("2.3.0-beta.1", "2.3.0"));
        assertTrue(UpdateChecker.isNewer("2.4.0-beta", "2.3.0"));
        assertTrue(UpdateChecker.isNewer("2.3.0", "2.3.0-beta.1"));
        assertFalse(UpdateChecker.isNewer("2.3.0", "2.3.0+build-7"));
    }
}
