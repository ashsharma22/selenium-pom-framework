package com.automation.framework.listeners;

import org.testng.annotations.Test;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** Framework self-test for WritesDataInterceptor rules (group "framework"). Offline. */
public class WritesDataInterceptorTest {

    @Test(groups = "framework")
    public void verifyWritesDataRemovedOnReadOnlyEnv() {
        assertTrue(WritesDataInterceptor.shouldRemove(new String[]{"regression", "writes-data"}, true), "UAT");
    }

    @Test(groups = "framework")
    public void verifyWritesDataKeptOnWritableEnv() {
        assertFalse(WritesDataInterceptor.shouldRemove(new String[]{"regression", "writes-data"}, false), "TEST");
    }

    @Test(groups = "framework")
    public void verifyOtherGroupsKeptOnReadOnlyEnv() {
        assertFalse(WritesDataInterceptor.shouldRemove(new String[]{"smoke", "db"}, true), "Read-only test on UAT");
    }
}
