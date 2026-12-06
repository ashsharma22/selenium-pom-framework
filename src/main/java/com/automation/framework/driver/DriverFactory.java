package com.automation.framework.driver;

import com.automation.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * File 12. DriverFactory – builds a new, fully configured WebDriver for Chrome or Edge.
 *
 * Purpose  : one place for every browser setting; tests and pages never call new ChromeDriver().
 * Builds only: it doesn't store drivers – DriverManager (File 13) keeps one per thread.
 * Used by  : DriverManager, DriverFactoryTest
 *
 * Logic:
 *   1. createDriver() reads the browser (BrowserType.current()) and headless from config.
 *   2. A switch expression over BrowserType picks ChromeDriver or EdgeDriver – no default branch.
 *   3. Shared Chromium options: page-load timeout from config, implicit wait 0,
 *      password and notification pop-ups off.
 *   4. Headless → fixed 1920x1080 window; otherwise maximised.
 *   5. Selenium Manager downloads chromedriver / msedgedriver automatically.
 * Key line : WebDriver driver = switch (browser) { case CHROME -> ...; case EDGE -> ...; };
 *
 * Trick to remember : "Options in, driver out – the factory builds, the manager holds."
 */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    private static final String HEADLESS_WINDOW_SIZE = "--window-size=1920,1080";

    // 🔕 Chrome/Edge password pop-ups ("Save password?", "Change your password") block SauceDemo clicks
    private static final Map<String, Object> BROWSER_PREFS = Map.of(
            "credentials_enable_service", false,
            "profile.password_manager_enabled", false,
            "profile.password_manager_leak_detection", false);

    private DriverFactory() {
        // utility class – no objects
    }

    /** Driver for this run: browser and headless from config (-D → env file → common). */
    public static WebDriver createDriver() {
        return createDriver(BrowserType.current(), ConfigReader.getBoolean("headless"));
    }

    /** New driver for the given browser. The caller owns it and must quit() it (DriverManager does). */
    public static WebDriver createDriver(BrowserType browser, boolean headless) {
        Objects.requireNonNull(browser, "browser must not be null");

        WebDriver driver = switch (browser) {                          // ★ KEY LOGIC – exhaustive, no default
            case CHROME -> new ChromeDriver(chromeOptions(headless));
            case EDGE -> new EdgeDriver(edgeOptions(headless));
        };

        LOG.info("Started {} (headless={})", browser.key(), headless);
        return driver;
    }

    private static ChromeOptions chromeOptions(boolean headless) {
        ChromeOptions options = new ChromeOptions();
        applyCommonOptions(options, headless);
        return options;
    }

    private static EdgeOptions edgeOptions(boolean headless) {
        EdgeOptions options = new EdgeOptions();
        applyCommonOptions(options, headless);
        return options;
    }

    /** Chrome and Edge are both Chromium, so they share the same settings. */
    private static void applyCommonOptions(ChromiumOptions<?> options, boolean headless) {
        // ⏱️ Timeouts go into the options, so bad config fails BEFORE a browser opens
        options.setPageLoadTimeout(Duration.ofSeconds(ConfigReader.getInt("timeout.page.load")));
        options.setImplicitWaitTimeout(Duration.ZERO);                 // explicit waits only (BasePage)

        options.addArguments("--disable-notifications");
        options.setExperimentalOption("prefs", BROWSER_PREFS);

        if (headless) {
            options.addArguments("--headless=new", HEADLESS_WINDOW_SIZE, "--disable-dev-shm-usage");
        } else {
            options.addArguments("--start-maximized");                 // 🖥️ maximise has no effect headless
        }
    }
}