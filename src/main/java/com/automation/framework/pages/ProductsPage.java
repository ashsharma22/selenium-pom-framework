package com.automation.framework.pages;

import org.openqa.selenium.By;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * File 22. ProductsPage – inventory list, sort, add/remove, cart badge.
 *
 * Ready check : sort dropdown (only this page has it).
 * Key line    : click(addButton(name)); waitForVisible(removeButton(name));  – act, then wait for the result
 * Trick       : "Name → slug → data-test."
 */
public final class ProductsPage extends BasePage {

    /** Sort options – the value is the <option value> in the dropdown. */
    public enum SortOption {
        NAME_A_TO_Z("az"), NAME_Z_TO_A("za"), PRICE_LOW_TO_HIGH("lohi"), PRICE_HIGH_TO_LOW("hilo");

        private final String value;

        SortOption(String value) {
            this.value = value;
        }
    }

    private final By pageTitle = By.cssSelector("[data-test='title']");
    private final By sortDropdown = By.cssSelector("[data-test='product-sort-container']");
    private final By itemNames = By.cssSelector("[data-test='inventory-item-name']");
    private final By itemPrices = By.cssSelector("[data-test='inventory-item-price']");
    private final By cartBadge = By.cssSelector("[data-test='shopping-cart-badge']");
    private final By cartLink = By.cssSelector("[data-test='shopping-cart-link']");

    public ProductsPage() {
        waitForVisible(sortDropdown);                                   // ★ KEY LOGIC – page-unique anchor
    }

    public String title() {
        return getText(pageTitle);                                      // "Products"
    }

    public List<String> productNames() {
        return getTexts(itemNames);
    }

    public List<BigDecimal> prices() {
        return getTexts(itemPrices).stream().map(PageText::money).toList();
    }

    /** Name → price in screen order – for the UI vs DB price check. */
    public Map<String, BigDecimal> pricesByName() {
        List<String> names = productNames();
        List<BigDecimal> prices = prices();
        if (names.size() != prices.size()) {
            throw new IllegalStateException(names.size() + " names but " + prices.size() + " prices on Products page");
        }
        Map<String, BigDecimal> byName = new LinkedHashMap<>();
        for (int i = 0; i < names.size(); i++) {
            byName.put(names.get(i), prices.get(i));
        }
        return byName;
    }

    public ProductsPage sortBy(SortOption option) {
        selectByValue(sortDropdown, option.value);
        return this;
    }

    public ProductsPage addToCart(String productName) {
        click(addButton(productName));
        waitForVisible(removeButton(productName));                      // 🛒 proof the cart changed
        return this;
    }

    public ProductsPage removeFromCart(String productName) {
        click(removeButton(productName));
        waitForVisible(addButton(productName));
        return this;
    }

    public boolean isInCart(String productName) {
        return isDisplayed(removeButton(productName));
    }

    /** Badge number; no badge = empty cart = 0 (no wait). */
    public int cartCount() {
        return isDisplayed(cartBadge) ? Integer.parseInt(getText(cartBadge)) : 0;
    }

    public CartPage openCart() {
        click(cartLink);
        return new CartPage();
    }

    private By addButton(String productName) {
        return By.cssSelector("[data-test='add-to-cart-" + PageText.slug(productName) + "']");
    }

    private By removeButton(String productName) {
        return By.cssSelector("[data-test='remove-" + PageText.slug(productName) + "']");
    }
}
