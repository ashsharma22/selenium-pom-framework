package com.automation.framework.integrations.jira;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.utils.DateTimeUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * File 21a. JiraBugReporter – turns a test failure into "comment on the open bug, else create one".
 *
 * Purpose  : one open Jira bug per failing test, with the latest screenshot; never a duplicate.
 * Rules    : never throws – a Jira problem must not change a test result; one decision at a time.
 * Used by  : TestListener.onTestFailure (File 24), only when jira.enabled=true (regression runs)
 *
 * Logic:
 *   1. In-run cache testId → key (Jira's search index lags a few seconds behind).
 *   2. Not cached → tracker.findOpenBug(testId) (fingerprint label, not Done).
 *   3. Found → addComment; not found → createBug. Remember the key in the cache.
 *   4. Attach the screenshot if there is one; an upload failure only logs.
 *   5. Any RuntimeException → WARN log, Optional.empty().
 * Key line : if (key != null) tracker.addComment(key, ...); else key = tracker.createBug(...);
 *
 * Trick to remember : "Cache, then Jira, then create – and never break the test."
 */
public final class JiraBugReporter {

    private static final Logger LOG = LogManager.getLogger(JiraBugReporter.class);

    private final BugTracker tracker;
    private final Map<String, String> reportedThisRun = new HashMap<>();   // guarded by synchronized report()

    public JiraBugReporter(BugTracker tracker) {
        this.tracker = Objects.requireNonNull(tracker, "tracker must not be null");
    }

    /** true only when this run asks for Jira – regression passes -Djira.enabled=true. */
    public static boolean isEnabled() {
        return ConfigReader.getBoolean("jira.enabled");
    }

    /** Comments on the open bug for this test or creates one; returns the key, or empty if Jira failed. */
    public synchronized Optional<String> report(TestFailure failure) {
        try {
            String key = reportedThisRun.get(failure.testId());                       // 1️⃣ already handled this run?
            if (key == null) {
                key = tracker.findOpenBug(failure.testId()).map(JiraIssue::key).orElse(null);   // 2️⃣ open in Jira?
            }
            if (key != null) {
                tracker.addComment(key, comment(failure));                            // ★ KEY LOGIC – known bug → comment
                LOG.info("Jira {}: comment added for {}", key, failure.testId());
            } else {
                key = tracker.createBug(failure.testId(), summary(failure), description(failure),
                        failure.stackTrace());                                        // 3️⃣ new bug
            }
            reportedThisRun.put(failure.testId(), key);
            attachScreenshot(key, failure.screenshot());
            return Optional.of(key);
        } catch (RuntimeException e) {
            // 🛡️ Jira down, bad token, wrong config – log it, never change the test result
            LOG.warn("Jira reporting skipped for {}: {}", failure.testId(), e.getMessage());
            return Optional.empty();
        }
    }

    // ===================== Helpers =====================

    private void attachScreenshot(String key, Path screenshot) {
        if (screenshot == null || !Files.exists(screenshot)) {
            return;                                                                   // API / DB test – nothing to attach
        }
        try {
            tracker.attachFile(key, screenshot);
        } catch (RuntimeException e) {
            LOG.warn("Screenshot not attached to {}: {}", key, e.getMessage());       // bug / comment already exists
        }
    }

    private static String summary(TestFailure failure) {
        return "[AUTO] " + failure.testName() + " failed – " + failure.firstErrorLine();
    }

    private static String description(TestFailure failure) {
        return "Test: " + failure.testId()
                + "\nEnvironment: " + ConfigReader.environment().key() + " | Browser: " + ConfigReader.get("browser")
                + "\nFirst failed: " + DateTimeUtil.now(DateTimeUtil.DISPLAY)
                + "\nError: " + failure.firstErrorLine()
                + "\nCreated automatically by the selenium-pom-framework listener.";
    }

    private static String comment(TestFailure failure) {
        return "Failed again on " + DateTimeUtil.now(DateTimeUtil.DISPLAY)
                + " (env=" + ConfigReader.environment().key() + ", browser=" + ConfigReader.get("browser") + ")"
                + "\nError: " + failure.firstErrorLine();
    }
}
