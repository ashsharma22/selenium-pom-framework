package com.automation.framework.listeners;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.DataRow;
import com.automation.framework.db.DbConnectionManager;
import com.automation.framework.driver.BrowserType;
import com.automation.framework.driver.DriverManager;
import com.automation.framework.integrations.jira.JiraBugReporter;
import com.automation.framework.integrations.jira.JiraClient;
import com.automation.framework.integrations.jira.TestFailure;
import com.automation.framework.reports.ExtentManager;
import com.automation.framework.utils.ScreenshotUtil;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * File 24. TestListener – watches every suite and test: report, screenshot, Jira, cleanup.
 *
 * Purpose  : tests only test; this class records what happened.
 * Rules    : never throws into TestNG; screenshot in onTestFailure (before @AfterMethod quits the browser).
 * Registered once in src/test/resources/META-INF/services/org.testng.ITestNGListener.
 *
 * Logic:
 *   1. onStart(suite)  → create the report; create the Jira reporter only if jira.enabled=true.
 *   2. onTestStart     → report entry with a stable test id (+ data row id).
 *   3. onTestFailure   → screenshot (if a browser exists) → Extent fail + image → Jira.
 *   4. onTestSkipped   → retried attempt: drop it; otherwise mark skipped with the reason.
 *   5. onFinish(suite) → flush the HTML, close the DB pool.
 * Key line : DriverManager.hasDriver() ? ScreenshotUtil.capture(testId) : Optional.empty()
 *
 * Trick to remember : "Start, shoot on failure, tell Jira, flush at the end."
 */
public class TestListener implements ISuiteListener, ITestListener {

    private static final Logger LOG = LogManager.getLogger(TestListener.class);

    private volatile JiraBugReporter jiraReporter;                        // null → Jira off for this run
    private final Set<String> retriedTests = ConcurrentHashMap.newKeySet();

    // ===================== Suite =====================

    @Override
    public void onStart(ISuite suite) {
        ExtentManager.reports();
        jiraReporter = createJiraReporter();
        LOG.info("Suite '{}' | env={} | browser={} | jira={}", suite.getName(),
                ConfigReader.environment().key(), BrowserType.current().key(), jiraReporter != null ? "on" : "off");
    }

    @Override
    public void onFinish(ISuite suite) {
        ExtentManager.flush();                                            // 📄 HTML written here
        DbConnectionManager.shutdown();                                   // no-op if no DB test ran
    }

    // ===================== Tests =====================

    @Override
    public void onTestStart(ITestResult result) {
        ExtentManager.startTest(testId(result), description(result), result.getMethod().getGroups());
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest test = currentOrNew(result);
        if (retriedTests.contains(testId(result))) {
            test.assignCategory("flaky").warning("Passed on retry – check for flakiness");
        }
        test.pass("Passed in " + (result.getEndMillis() - result.getStartMillis()) + " ms");
        ExtentManager.endTest();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String testId = testId(result);
        ExtentTest test = currentOrNew(result);
        Throwable error = result.getThrowable() != null ? result.getThrowable()
                : new AssertionError("Failed without an exception");

        Optional<Path> screenshot = DriverManager.hasDriver()
                ? ScreenshotUtil.capture(testId)                         // ★ KEY LOGIC – browser still open
                : Optional.empty();                                       // API / DB test – no browser

        screenshot.flatMap(TestListener::toBase64).ifPresentOrElse(
                base64 -> test.fail(error, MediaEntityBuilder.createScreenCaptureFromBase64String(base64, testId).build()),
                () -> test.fail(error));

        reportToJira(testId, error, screenshot, test);
        ExtentManager.endTest();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = currentOrNew(result);
        if (result.wasRetried()) {                                        // 🔁 TestNG will run it again (File 24a)
            retriedTests.add(testId(result));
            ExtentManager.removeTest(test);                               // only the final attempt stays
            LOG.warn("{} failed – retrying: {}", testId(result), String.valueOf(result.getThrowable()));
        } else if (result.getThrowable() != null) {
            test.skip(result.getThrowable());                             // e.g. SkipException reason
        } else {
            test.skip("Skipped");
        }
        ExtentManager.endTest();
    }

    // ===================== Helpers =====================

    /** "LoginTest.verifyLockedOut", or "CheckoutTest.verifyCheckout[TC_CHK_02]" for a data row. */
    static String testId(ITestResult result) {
        return testId(result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName(), result.getParameters());
    }

    static String testId(String className, String methodName, Object[] parameters) {
        String id = className + "." + methodName;
        if (parameters != null && parameters.length > 0 && parameters[0] instanceof DataRow row) {
            return id + "[" + row.id() + "]";                             // stable per row → one bug per row
        }
        return id;
    }

    static String stackTrace(Throwable error) {
        if (error == null) {
            return "";
        }
        StringWriter text = new StringWriter();
        error.printStackTrace(new PrintWriter(text));
        return text.toString();
    }

    private static String description(ITestResult result) {
        Object[] parameters = result.getParameters();
        if (parameters.length > 0 && parameters[0] instanceof DataRow row) {
            return row.description();
        }
        String description = result.getMethod().getDescription();
        return description == null ? "" : description;
    }

    /** A test skipped by a failed @BeforeMethod never got onTestStart – create its entry now. */
    private static ExtentTest currentOrNew(ITestResult result) {
        return ExtentManager.currentTest().orElseGet(() ->
                ExtentManager.startTest(testId(result), description(result), result.getMethod().getGroups()));
    }

    /** Same PNG bytes for the report – one capture, two uses. */
    private static Optional<String> toBase64(Path png) {
        try {
            return Optional.of(Base64.getEncoder().encodeToString(Files.readAllBytes(png)));
        } catch (IOException e) {
            LOG.warn("Screenshot not embedded in report: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private void reportToJira(String testId, Throwable error, Optional<Path> screenshot, ExtentTest test) {
        if (jiraReporter == null) {
            return;                                                       // smoke / local run
        }
        TestFailure failure = new TestFailure(testId, testId, error.getMessage(), stackTrace(error),
                screenshot.orElse(null));
        jiraReporter.report(failure).ifPresent(key -> test.info("Jira bug: " + key));   // never throws
    }

    private static JiraBugReporter createJiraReporter() {
        if (!JiraBugReporter.isEnabled()) {
            return null;
        }
        try {
            return new JiraBugReporter(new JiraClient());
        } catch (RuntimeException e) {                                   // bad config or key missing
            LOG.warn("Jira reporting off for this run: {}", e.getMessage());
            return null;
        }
    }
}
