package com.automation.framework.pages;

import com.automation.framework.config.ConfigReader;
import org.openqa.selenium.By;

/**
 * File 22. LoginPage – SauceDemo login screen.
 *
 * Happy path  : login(...) → ProductsPage (its constructor waits for the products page).
 * Error path  : loginExpectingError(...) → this (waits for the error box).
 * Trick       : "Happy path returns the next page, error path returns this."
 */
public final class LoginPage extends BasePage {

    private final By usernameInput = By.id("user-name");
    private final By passwordInput = By.id("password");
    private final By loginButton = By.id("login-button");
    private final By errorMessage = By.cssSelector("[data-test='error']");

    public LoginPage open() {
        navigateTo(ConfigReader.get("ui.url"));
        waitForVisible(loginButton);                                    // 🚪 page ready
        return this;
    }

    /** Logs in with ui.username + decrypted ui.password for the current env. */
    public ProductsPage loginAsDefaultUser() {
        return login(ConfigReader.get("ui.username"), ConfigReader.getSecret("ui.password"));
    }

    public ProductsPage login(String username, String password) {
        submit(username, password);
        return new ProductsPage();                                      // ★ KEY LOGIC – next page waits for itself
    }

    public LoginPage loginExpectingError(String username, String password) {
        submit(username, password);
        waitForVisible(errorMessage);
        return this;
    }

    public String errorMessage() {
        return getText(errorMessage);
    }

    public boolean isErrorDisplayed() {
        return isDisplayed(errorMessage);
    }

    private void submit(String username, String password) {
        type(usernameInput, username);                                  // use "" for an empty field, never null
        type(passwordInput, password);
        click(loginButton);
    }
}
