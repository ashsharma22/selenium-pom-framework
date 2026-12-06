package com.automation.framework.driver;

import com.automation.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

/**
 * File 13. DriverManager – holds one WebDriver per thread (ThreadLocal).
 *
 * Purpose  : parallel tests each get their own browser; nobody shares or leaks a driver.
 * Builds?  : no – DriverFactory builds, DriverManager holds.
 * Used by  : BaseTest (init / quit), BasePage + ScreenshotUtil (getDriver), TestListener (hasDriver)
 *
 * Logic:
 *   1. One static ThreadLocal<WebDriver>: a single variable, a separate slot per thread.
 *   2. initDriver() → refuses a second driver on the same thread, else factory → set().
 *   3. getDriver()  → this thread's driver, or a clear error if initDriver() wasn't called.
 *   4. quitDriver() → quit() in try, remove() in finally – the slot is cleared even if quit fails.
 * Key line : finally { DRIVER.remove(); }
 *
 * Trick to remember : "Set in Before, Get in between, Quit and Remove in After."
 */
public final class DriverManager {

    private static final Logger LOG = LogManager.getLogger(DriverManager.class);

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();   // 🧵 one slot per thread

    private DriverManager() {
        // utility class – no objects
    }

    /** Creates this thread's driver from config (-Dbrowser, -Dheadless). */
    public static void initDriver() {
        initDriver(BrowserType.current(), ConfigReader.getBoolean("headless"));
    }

    /** Creates this thread's driver for the given browser. Fails if this thread already has one. */
    public static void initDriver(BrowserType browser, boolean headless) {
        if (DRIVER.get() != null) {
            throw new IllegalStateException("A driver is already open on thread '" + threadName()
                    + "'. Call quitDriver() first – an earlier test probably missed its teardown.");
        }
        DRIVER.set(DriverFactory.createDriver(browser, headless));
        LOG.info("Driver set for thread {}", threadName());
    }

    /** This thread's driver. */
    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No driver for thread '" + threadName()
                    + "'. Call DriverManager.initDriver() in @BeforeMethod.");
        }
        return driver;
    }

    /** true if this thread has an open driver – e.g. before taking a failure screenshot. */
    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    /** Quits this thread's browser and clears the slot. Safe to call when there is no driver. */
    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            return;                                                    // setup failed earlier – nothing to quit
        }
        try {
            driver.quit();
            LOG.info("Driver quit for thread {}", threadName());
        } catch (WebDriverException e) {
            // 🧹 teardown: browser may already be dead; log it so the remaining tests still run
            LOG.warn("Driver quit failed on thread {}: {}", threadName(), e.getMessage());
        } finally {
            DRIVER.remove();                                           // ★ KEY LOGIC – always clear the slot
        }
    }

    private static String threadName() {
        return Thread.currentThread().getName();
    }
}