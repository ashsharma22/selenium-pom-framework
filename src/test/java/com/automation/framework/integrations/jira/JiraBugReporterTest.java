package com.automation.framework.integrations.jira;

import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for JiraBugReporter (group "framework"). Offline – uses an in-memory FakeTracker,
 * so no real Jira issues are created. JiraClient itself is tested live in JiraClientTest.
 */
public class JiraBugReporterTest {

    private static final String TEST_ID = "LoginTest.verifyLockedOut";

    @Test(groups = "framework")
    public void verifyFirstFailureCreatesBugWithScreenshot() throws IOException {
        FakeTracker tracker = new FakeTracker();
        Path png = Files.createTempFile("shot-", ".png");
        try {
            Optional<String> key = new JiraBugReporter(tracker).report(failure(png));

            assertEquals(key.orElse("none"), "ECOM-1", "New bug key");
            assertEquals(tracker.created.size(), 1, "One bug created");
            assertTrue(tracker.created.get(0).startsWith("[AUTO] LoginTest.verifyLockedOut failed"), "Summary");
            assertEquals(tracker.attachments, List.of("ECOM-1"), "Screenshot attached");
        } finally {
            Files.delete(png);
        }
    }

    @Test(groups = "framework")
    public void verifySecondFailureInSameRunComments() {
        FakeTracker tracker = new FakeTracker();
        JiraBugReporter reporter = new JiraBugReporter(tracker);

        reporter.report(failure(null));
        reporter.report(failure(null));

        assertEquals(tracker.created.size(), 1, "Still one bug");
        assertEquals(tracker.comments, List.of("ECOM-1"), "Second failure → comment");
        assertEquals(tracker.searches, 1, "Second failure used the in-run cache, not Jira search");
    }

    @Test(groups = "framework")
    public void verifyExistingOpenBugGetsComment() {
        FakeTracker tracker = new FakeTracker();
        tracker.openBugs.put(TEST_ID, "ECOM-42");                       // bug from an earlier night, still open

        Optional<String> key = new JiraBugReporter(tracker).report(failure(null));

        assertEquals(key.orElse("none"), "ECOM-42", "Existing key returned");
        assertTrue(tracker.created.isEmpty(), "No duplicate created");
        assertEquals(tracker.comments, List.of("ECOM-42"), "Comment on the open bug");
    }

    @Test(groups = "framework")
    public void verifyJiraErrorNeverThrows() {
        FakeTracker tracker = new FakeTracker();
        tracker.down = true;                                            // every call throws, like Jira being down

        Optional<String> key = new JiraBugReporter(tracker).report(failure(null));

        assertTrue(key.isEmpty(), "Nothing reported, and no exception reached the test");
    }

    @Test(groups = "framework")
    public void verifyNullErrorMessageIsHandled() {
        TestFailure npe = new TestFailure(TEST_ID, TEST_ID, null, "java.lang.NullPointerException", null);
        assertEquals(npe.firstErrorLine(), "No error message", "NPE has a null message");
        assertEquals(new JiraBugReporter(new FakeTracker()).report(npe).orElse("none"), "ECOM-1", "Still reported");
    }

    // ---- helpers ----

    private static TestFailure failure(Path screenshot) {
        return new TestFailure(TEST_ID, TEST_ID, "Expected [Products] but found [Login]\nmore detail",
                "java.lang.AssertionError: Expected [Products]...", screenshot);
    }

    /** In-memory BugTracker: records every call so the test can check what the reporter did. */
    private static final class FakeTracker implements BugTracker {

        final Map<String, String> openBugs = new HashMap<>();          // testId → key
        final List<String> created = new ArrayList<>();                // summaries
        final List<String> comments = new ArrayList<>();               // keys commented on
        final List<String> attachments = new ArrayList<>();            // keys with a file
        int searches;
        boolean down;

        @Override
        public Optional<JiraIssue> findOpenBug(String testId) {
            failIfDown();
            searches++;
            return Optional.ofNullable(openBugs.get(testId)).map(key -> new JiraIssue(key, "summary", "To Do"));
        }

        @Override
        public String createBug(String testId, String summary, String description, String stackTrace) {
            failIfDown();
            created.add(summary);
            return "ECOM-" + created.size();
        }

        @Override
        public void addComment(String key, String text) {
            failIfDown();
            comments.add(key);
        }

        @Override
        public void attachFile(String key, Path file) {
            failIfDown();
            attachments.add(key);
        }

        private void failIfDown() {
            if (down) {
                throw new IllegalStateException("Jira create bug failed: HTTP 503");
            }
        }
    }
}
