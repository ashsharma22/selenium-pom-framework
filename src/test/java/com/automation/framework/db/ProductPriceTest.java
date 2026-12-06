package com.automation.framework.db;

import com.automation.framework.base.BaseTest;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * File 25b. UI vs DB: every price shown on the Products page matches the products table (source of truth).
 * SoftAssert reports every mismatch in one failure.
 */
public class ProductPriceTest extends BaseTest {

    private static final String ACTIVE_PRICES = "SELECT product_name, price FROM products WHERE is_active = ?";

    @Test(groups = {"regression", "db"}, description = "UI prices match the database")
    public void verifyUiPricesMatchDatabase() {
        Map<String, BigDecimal> uiPrices = loginAsDefaultUser().pricesByName();
        Map<String, BigDecimal> dbPrices = dbPricesByName();

        SoftAssert soft = new SoftAssert();                                     // one per test – thread-safe
        soft.assertEquals(uiPrices.keySet(), dbPrices.keySet(), "Same products on UI and in DB");
        dbPrices.forEach((name, dbPrice) -> {
            BigDecimal uiPrice = uiPrices.get(name);
            soft.assertTrue(uiPrice != null && uiPrice.compareTo(dbPrice) == 0,   // compareTo: ignores scale
                    name + ": UI " + uiPrice + " vs DB " + dbPrice);
        });
        soft.assertAll();                                                       // ★ KEY LOGIC – fail once, list all
    }

    private static Map<String, BigDecimal> dbPricesByName() {
        List<Map<String, Object>> rows = DbQueryExecutor.queryForList(ACTIVE_PRICES, true);
        Map<String, BigDecimal> byName = new HashMap<>();
        rows.forEach(row -> byName.put((String) row.get("product_name"), (BigDecimal) row.get("price")));
        return byName;
    }
}
