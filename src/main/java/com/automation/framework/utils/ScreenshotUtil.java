package com.automation.framework.utils;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.driver.DriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriverException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * File 15. ScreenshotUtil – screenshots of this thread's browser, for failed tests.
 *
 * Purpose  : PNG file for Jira + CI artifacts, Base64 for the Extent report.
 * Rule     : never throws – a screenshot problem must not hide the real test failure.
 * Used by  : TestListener (File 24), JiraBugReporter (File 21)
 *
 * Logic:
 *   1. No driver on this thread → log a warning, return empty.
 *   2. File name = safe test name + timestamp + thread id → unique even in parallel runs.
 *   3. Cast the driver to TakesScreenshot and get the PNG bytes.
 *   4. Create screenshots/ if needed and write the file; return its path.
 *   5. Any failure → log a warning, return empty.
 * Key line : ((TakesScreenshot) DriverManager.getDriver()).getScreenshotAs(OutputType.BYTES);
 *
 * Trick to remember : "Check the driver, name it uniquely, cast and capture, never throw."
 */
public final class ScreenshotUtil {

    private static final Logger LOG = LogManager.getLogger(ScreenshotUtil.class);

    private ScreenshotUtil() {
        // utility class – no objects
    }

    /** Saves a PNG of this thread's browser. Empty if there is no driver or the capture failed. */
    public static Optional<Path> capture(String testName) {
        if (!DriverManager.hasDriver()) {
            LOG.warn("No driver on thread {} – screenshot skipped for {}", threadName(), testName);
            return Optional.empty();
        }
        String fileName = safeName(testName) + "_" + DateTimeUtil.timestamp()
                + "_t" + Thread.currentThread().threadId() + ".png";            // 🔑 unique in parallel runs
        Path folder = Path.of(ConfigReader.get("screenshots.dir"));
        try {
            byte[] png = ((TakesScreenshot) DriverManager.getDriver())
                    .getScreenshotAs(OutputType.BYTES);                          // ★ KEY LOGIC – cast and capture
            Files.createDirectories(folder);
            Path file = folder.resolve(fileName);
            Files.write(file, png);
            LOG.info("Screenshot saved: {}", file);
            return Optional.of(file);
        } catch (IOException | WebDriverException e) {
            // 📸 never hide the real failure because of a screenshot problem
            LOG.warn("Screenshot failed for {}: {}", testName, e.getMessage());
            return Optional.empty();
        }
    }

    /** Base64 PNG of this thread's browser, for embedding in the Extent report. */
    public static Optional<String> captureAsBase64() {
        if (!DriverManager.hasDriver()) {
            LOG.warn("No driver on thread {} – Base64 screenshot skipped", threadName());
            return Optional.empty();
        }
        try {
            return Optional.of(((TakesScreenshot) DriverManager.getDriver()).getScreenshotAs(OutputType.BASE64));
        } catch (WebDriverException e) {
            LOG.warn("Base64 screenshot failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** "verify login [TC 01]" → "verify_login__TC_01_" – safe on Windows, Linux and in URLs. */
    static String safeName(String text) {
        if (text == null || text.isBlank()) {
            return "screenshot";
        }
        return text.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static String threadName() {
        return Thread.currentThread().getName();
    }
}