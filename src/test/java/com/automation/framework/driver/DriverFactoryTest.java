package com.automation.framework.driver;

import com.automation.framework.config.ConfigReader;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.Arrays;

import static org.testng.Assert.assertEquals;

/**
 * Framework self-test for DriverFactory (groups "framework", "browser").
 * Opens a real headless browser – one run per BrowserType.
 * (Framework self-tests may use the driver directly; real tests go through pages.)
 */
public class DriverFactoryTest {

    @DataProvider(name = "browsers")
    public Object[][] browsers() {
        return Arrays.stream(BrowserType.values())
                .map(browser -> new Object[]{browser})
                .toArray(Object[][]::new);                              // [[CHROME], [EDGE]]
    }

    @Test(groups = {"framework", "browser"}, dataProvider = "browsers")
    public void verifyDriverOpensAppWithConfiguredTimeouts(BrowserType browser) {
        WebDriver driver = DriverFactory.createDriver(browser, true);
        try {
            driver.get(ConfigReader.get("ui.url"));
            assertEquals(driver.getTitle(), "Swag Labs", "SauceDemo title on " + browser.key());

            WebDriver.Timeouts timeouts = driver.manage().timeouts();
            assertEquals(timeouts.getImplicitWaitTimeout(), Duration.ZERO, "Implicit wait must be 0");
            assertEquals(timeouts.getPageLoadTimeout(),
                    Duration.ofSeconds(ConfigReader.getInt("timeout.page.load")), "Page load timeout from config");
        } finally {
            driver.quit();                                             // 🧹 always close the browser
        }
    }
}