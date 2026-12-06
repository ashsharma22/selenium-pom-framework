package com.automation.framework.pages;

import java.math.BigDecimal;
import java.util.Locale;

/** File 22. Text helpers shared by the SauceDemo pages (package-private – pages only). */
final class PageText {

    private PageText() {
    }

    /** "$29.99", "Item total: $39.98", "Tax: $3.20" → 29.99 / 39.98 / 3.20 */
    static BigDecimal money(String text) {
        String amount = text.replaceAll("[^0-9.]", "");                 // 💰 keep digits and the dot
        if (amount.isEmpty()) {
            throw new IllegalArgumentException("No amount in text: '" + text + "'");
        }
        return new BigDecimal(amount);
    }

    /** "Sauce Labs Backpack" → "sauce-labs-backpack" – SauceDemo's data-test suffix. */
    static String slug(String productName) {
        return productName.toLowerCase(Locale.ROOT).replace(' ', '-');
    }
}
