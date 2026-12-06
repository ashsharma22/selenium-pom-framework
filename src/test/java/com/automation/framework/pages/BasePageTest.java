package com.automation.framework.pages;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.driver.BrowserType;
import com.automation.framework.driver.DriverManager;
import org.openqa.selenium.By;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for BasePage (groups "framework", "browser").
 * Uses a tiny test-only page on the SauceDemo login screen. Real pages come in File 22.
 */
public class BasePageTest {

    private ProbePage page;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        DriverManager.initDriver(BrowserType.current(), true);
        page = new ProbePage();
        page.open();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverManager.quitDriver();
    }

    @Test(groups = {"framework", "browser"})
    public void verifyTitleAndUrl() {
        assertEquals(page.getTitle(), "Swag Labs", "Page title");
        assertTrue(page.getCurrentUrl().startsWith(ConfigReader.get("ui.url")), "URL should be the app URL");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyTypeAndReadBack() {
        page.enterUsername("standard_user");
        assertEquals(page.username(), "standard_user", "Typed value");
        assertEquals(page.usernamePlaceholder(), "Username", "Placeholder attribute");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyErrorShownOnEmptyLogin() {
        assertFalse(page.isErrorShown(), "No error before clicking Login");
        page.clickLogin();
        assertEquals(page.errorText(), "Epic sadface: Username is required", "Error message");
        assertTrue(page.isErrorShown(), "Error visible after clicking Login");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyIsDisplayedDoesNotWait() {
        long start = System.currentTimeMillis();
        assertFalse(page.isMissingElementShown(), "Element that doesn't exist");
        long tookMs = System.currentTimeMillis() - start;
        assertTrue(tookMs < 2000, "isDisplayed should not wait for the timeout, took " + tookMs + " ms");
    }

    /** Minimal page used only to exercise BasePage – same package, so protected methods are reachable. */
    private static final class ProbePage extends BasePage {

        private final By usernameInput = By.id("user-name");
        private final By loginButton = By.id("login-button");
        private final By errorMessage = By.cssSelector("[data-test='error']");
        private final By missingElement = By.id("no-such-element");

        void open() {
            navigateTo(ConfigReader.get("ui.url"));
        }

        void enterUsername(String username) {
            type(usernameInput, username);
        }

        String username() {
            return getInputValue(usernameInput);
        }

        String usernamePlaceholder() {
            return getAttribute(usernameInput, "placeholder");
        }

        void clickLogin() {
            click(loginButton);
        }

        String errorText() {
            return getText(errorMessage);
        }

        boolean isErrorShown() {
            return isDisplayed(errorMessage);
        }

        boolean isMissingElementShown() {
            return isDisplayed(missingElement);
        }
    }
}