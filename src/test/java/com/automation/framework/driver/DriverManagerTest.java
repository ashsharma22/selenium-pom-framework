package com.automation.framework.driver;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.testng.annotations.Test;

import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for DriverManager (groups "framework", "browser").
 * Opens headless Chrome: 1 browser for the lifecycle test, 2 for the thread test.
 */
public class DriverManagerTest {

    @Test(groups = "framework",
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "No driver for thread.*")
    public void verifyGetDriverWithoutInitFailsFast() {
        DriverManager.quitDriver();                                    // make sure this thread's slot is empty
        DriverManager.getDriver();
    }

    @Test(groups = {"framework", "browser"})
    public void verifyDriverLifecycle() {
        DriverManager.initDriver(BrowserType.CHROME, true);
        try {
            assertTrue(DriverManager.hasDriver(), "Driver should exist after init");
            assertThrows(IllegalStateException.class,
                    () -> DriverManager.initDriver(BrowserType.CHROME, true));   // second init on same thread
        } finally {
            DriverManager.quitDriver();
        }
        assertFalse(DriverManager.hasDriver(), "Slot should be empty after quit");
        DriverManager.quitDriver();                                    // second quit must not throw
    }

    @Test(groups = {"framework", "browser"})
    public void verifyEachThreadGetsItsOwnDriver() throws Exception {
        CyclicBarrier bothOpen = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Callable<String> task = () -> {
            DriverManager.initDriver(BrowserType.CHROME, true);
            try {
                WebDriver mine = DriverManager.getDriver();
                bothOpen.await(60, TimeUnit.SECONDS);                  // ⏸️ both threads now hold a driver
                assertSame(DriverManager.getDriver(), mine, "Thread must still see its own driver");
                return ((RemoteWebDriver) mine).getSessionId().toString();
            } finally {
                DriverManager.quitDriver();
            }
        };

        try {
            Future<String> first = pool.submit(task);
            Future<String> second = pool.submit(task);
            assertNotEquals(first.get(), second.get(), "Each thread must have its own browser session");
        } finally {
            pool.shutdownNow();
        }
    }
}