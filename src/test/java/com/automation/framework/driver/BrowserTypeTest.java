package com.automation.framework.driver;

import com.automation.framework.config.ConfigReader;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/**
 * Framework self-test for BrowserType (group "framework").
 * Works with any browser: run with no -Dbrowser (chrome) or with -Dbrowser=edge.
 */
public class BrowserTypeTest {

    @Test(groups = "framework")
    public void verifyCurrentMatchesConfig() {
        assertEquals(BrowserType.current(), BrowserType.from(ConfigReader.get("browser")),
                "Browser for this run should come from config");
    }

    @Test(groups = "framework")
    public void verifyFromIgnoresCaseAndSpaces() {
        assertEquals(BrowserType.from(" EDGE "), BrowserType.EDGE, "Upper case with spaces");
        assertEquals(BrowserType.from("Chrome"), BrowserType.CHROME, "Mixed case");
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = "Unsupported browser 'firefox'.*")
    public void verifyUnsupportedBrowserFailsFast() {
        BrowserType.from("firefox");
    }

    @Test(groups = "framework", expectedExceptions = IllegalArgumentException.class)
    public void verifyBlankBrowserFailsFast() {
        BrowserType.from(" ");
    }
}