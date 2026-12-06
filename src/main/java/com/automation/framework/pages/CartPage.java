package com.automation.framework.pages;

import org.openqa.selenium.By;

import java.util.List;

/**
 * File 22. CartPage – items in the cart, remove, continue shopping, checkout.
 * Ready check : Checkout button. Empty cart → empty list without waiting.
 */
public final class CartPage extends BasePage {

    private final By checkoutButton = By.cssSelector("[data-test='checkout']");
    private final By continueShoppingButton = By.cssSelector("[data-test='continue-shopping']");
    private final By cartItems = By.cssSelector("[data-test='inventory-item']");
    private final By itemNames = By.cssSelector("[data-test='inventory-item-name']");

    public CartPage() {
        waitForVisible(checkoutButton);                                 // ★ page-unique anchor
    }

    public List<String> itemNames() {
        return isDisplayed(cartItems) ? getTexts(itemNames) : List.of();   // getTexts would time out on 0 items
    }

    public int itemCount() {
        return itemNames().size();
    }

    public CartPage remove(String productName) {
        By removeButton = By.cssSelector("[data-test='remove-" + PageText.slug(productName) + "']");
        click(removeButton);
        waitForInvisible(removeButton);                                 // item row is gone
        return this;
    }

    public ProductsPage continueShopping() {
        click(continueShoppingButton);
        return new ProductsPage();
    }

    public CheckoutPage checkout() {
        click(checkoutButton);
        return new CheckoutPage();
    }
}
