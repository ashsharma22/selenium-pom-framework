package com.automation.framework.base;

import com.automation.framework.driver.DriverManager;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Framework self-test for BaseTest (groups "framework", "browser"). */
public class BaseTestSelfTest extends BaseTest {

    @Test(groups = {"framework", "browser"})
    public void verifyBrowserOpenedForThisTest() {
        assertTrue(DriverManager.hasDriver(), "@BeforeMethod opened a browser on this thread");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyLoginHelperLandsOnProducts() {
        assertEquals(loginAsDefaultUser().title(), "Products", "loginAsDefaultUser()");
    }
}
