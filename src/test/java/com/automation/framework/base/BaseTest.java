package com.automation.framework.base;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.driver.BrowserType;
import com.automation.framework.driver.DriverManager;
import com.automation.framework.pages.LoginPage;
import com.automation.framework.pages.ProductsPage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.lang.reflect.Method;

/**
 * File 23. BaseTest – parent of every UI test class.
 *
 * Purpose  : fresh browser per test method (parallel-safe), always closed; helpers to start a flow.
 * Rules    : no assertions, no locators; screenshots/reports belong to the listener (File 24).
 *
 * Logic:
 *   1. @BeforeMethod(alwaysRun) → log test + env + browser, DriverManager.initDriver().
 *   2. Test runs; on failure the listener runs first (browser still open → screenshot).
 *   3. @AfterMethod(alwaysRun) → DriverManager.quitDriver() (quit + ThreadLocal remove).
 * Key line : @BeforeMethod(alwaysRun = true) – runs even when -Dgroups filters the tests
 *
 * Trick to remember : "Open before, quit after, always – and the listener sees it in between."
 */
public abstract class BaseTest {

    protected final Logger log = LogManager.getLogger(getClass());   // logger named after the test class

    @BeforeMethod(alwaysRun = true)                                  // ★ KEY LOGIC – not skipped by group filters
    public final void startBrowser(Method method) {
        log.info("Start {} | env={} | browser={}", method.getName(),
                ConfigReader.environment().key(), BrowserType.current().key());
        DriverManager.initDriver();                                  // 🌐 browser + headless from config
    }

    @AfterMethod(alwaysRun = true)
    public final void quitBrowser() {
        DriverManager.quitDriver();                                  // 🧹 safe even if the browser never started
    }

    /** Opens the app's login page. */
    protected LoginPage openApp() {
        return new LoginPage().open();
    }

    /** Opens the app and logs in with the env's default user. */
    protected ProductsPage loginAsDefaultUser() {
        return openApp().loginAsDefaultUser();
    }
}
