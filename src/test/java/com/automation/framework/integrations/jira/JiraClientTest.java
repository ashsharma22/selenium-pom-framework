package com.automation.framework.integrations.jira;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.security.CryptoUtil;
import com.automation.framework.utils.DateTimeUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for JiraClient.
 * Offline tests (group "framework") always run. Live tests (group "jira") create a REAL bug in ECOM
 * and delete it again – they run only with -Djira.enabled=true and FW_SECRET_KEY set.
 */
public class JiraClientTest {

    private static final Logger LOG = LogManager.getLogger(JiraClientTest.class);
    private static final int SEARCH_ATTEMPTS = 10;

    @Test(groups = "framework")
    public void verifyFingerprintIsLabelSafe() {
        assertEquals(JiraClient.fingerprint("LoginTest.verify login [TC 01]"), "auto-LoginTest.verify_login__TC_01_",
                "Spaces and brackets replaced");
        assertEquals(JiraClient.fingerprint(" "), "auto-unknown", "Blank test id");
    }

    @Test(groups = "framework")
    public void verifyAdfDescription() {
        Map<String, Object> doc = JiraClient.adf("Expected 200\nbut was 500", "java.lang.AssertionError");
        List<?> content = (List<?>) doc.get("content");
        assertEquals(doc.get("type"), "doc", "ADF root");
        assertEquals(content.size(), 3, "2 paragraphs + 1 code block");
    }

    @Test(groups = {"framework", "jira"})
    public void verifyBugLifecycle() throws Exception {
        requireJira();
        JiraClient jira = new JiraClient();
        String testId = "JiraClientTest.selfTest_" + TestDataFactory.uniqueId();

        String key = jira.createBug(testId, "[AUTO] Jira self-test – safe to delete",
                "Created by JiraClientTest.\nDeleted at the end of the test.",
                "java.lang.AssertionError: demo\n\tat demo.DemoTest.verify(DemoTest.java:1)");
        try {
            assertTrue(key.startsWith(ConfigReader.get("jira.project.key") + "-"), "Key like ECOM-12: " + key);
            assertEquals(findWithRetry(jira, testId).map(JiraIssue::key).orElse("none"), key,
                    "Open bug found by fingerprint label");

            jira.addComment(key, "Failed again in run " + DateTimeUtil.timestamp());
            Path file = Files.createTempFile("jira-selftest-", ".txt");
            Files.writeString(file, "Attachment from JiraClientTest");
            jira.attachFile(key, file);
            Files.delete(file);

            assertNotEquals(jira.getIssue(key).status(), "Done", "A new bug is open");
        } finally {
            try {
                jira.deleteIssue(key);                                      // 🧹 leave the board clean
            } catch (IllegalStateException e) {
                LOG.warn("Could not delete {} – delete it by hand: {}", key, e.getMessage());
            }
        }
    }

    @Test(groups = {"framework", "jira"})
    public void verifyNoOpenBugForUnknownTest() {
        requireJira();
        assertTrue(new JiraClient().findOpenBug("NoSuchTest_" + TestDataFactory.uniqueId()).isEmpty(),
                "Unknown test id → no open bug");
    }

    // ---- helpers ----

    /** Jira's search index is eventually consistent – a new issue can take a few seconds to appear. */
    private Optional<JiraIssue> findWithRetry(JiraClient jira, String testId) throws InterruptedException {
        for (int attempt = 1; attempt <= SEARCH_ATTEMPTS; attempt++) {
            Optional<JiraIssue> found = jira.findOpenBug(testId);
            if (found.isPresent()) {
                return found;
            }
            Thread.sleep(1000);                                             // polling an index, not waiting on UI
        }
        return Optional.empty();
    }

    private void requireJira() {
        if (!ConfigReader.getBoolean("jira.enabled") || System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {
            throw new SkipException("Live Jira test – run with -Djira.enabled=true and FW_SECRET_KEY set");
        }
    }
}
