package com.automation.framework.pages;

import org.openqa.selenium.By;

import java.math.BigDecimal;

/**
 * File 22. CheckoutPage – SauceDemo's 3 checkout screens: information → overview → complete.
 * Ready check : First Name field. Each step waits for the next screen's anchor.
 * (A bigger app would split this into 3 page classes; here each screen is tiny.)
 */
public final class CheckoutPage extends BasePage {

    // Step 1 – your information
    private final By firstNameInput = By.cssSelector("[data-test='firstName']");
    private final By lastNameInput = By.cssSelector("[data-test='lastName']");
    private final By postalCodeInput = By.cssSelector("[data-test='postalCode']");
    private final By continueButton = By.cssSelector("[data-test='continue']");
    private final By errorMessage = By.cssSelector("[data-test='error']");
    // Step 2 – overview
    private final By itemTotalLabel = By.cssSelector("[data-test='subtotal-label']");
    private final By taxLabel = By.cssSelector("[data-test='tax-label']");
    private final By totalLabel = By.cssSelector("[data-test='total-label']");
    private final By finishButton = By.cssSelector("[data-test='finish']");
    // Step 3 – complete
    private final By completeHeader = By.cssSelector("[data-test='complete-header']");
    private final By backHomeButton = By.cssSelector("[data-test='back-to-products']");

    public CheckoutPage() {
        waitForVisible(firstNameInput);                                 // ★ page-unique anchor
    }

    public CheckoutPage fillDetails(String firstName, String lastName, String postalCode) {
        type(firstNameInput, firstName);
        type(lastNameInput, lastName);
        type(postalCodeInput, postalCode);
        return this;
    }

    public CheckoutPage continueToOverview() {
        click(continueButton);
        waitForVisible(finishButton);                                   // ➡️ overview screen loaded
        return this;
    }

    public CheckoutPage continueExpectingError() {
        click(continueButton);
        waitForVisible(errorMessage);
        return this;
    }

    public BigDecimal itemTotal() {
        return PageText.money(getText(itemTotalLabel));                 // "Item total: $39.98" → 39.98
    }

    public BigDecimal tax() {
        return PageText.money(getText(taxLabel));
    }

    public BigDecimal total() {
        return PageText.money(getText(totalLabel));
    }

    public CheckoutPage finish() {
        click(finishButton);
        waitForVisible(completeHeader);                                 // ✅ order placed
        return this;
    }

    public String completeHeader() {
        return getText(completeHeader);
    }

    public String errorMessage() {
        return getText(errorMessage);
    }

    public ProductsPage backHome() {
        click(backHomeButton);
        return new ProductsPage();
    }
}
