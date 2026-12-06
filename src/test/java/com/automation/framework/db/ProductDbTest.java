package com.automation.framework.db;

import com.automation.framework.config.ConfigReader;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** File 25b. Product table checks – pure DB, no browser. Read-only, so they also run on UAT. */
public class ProductDbTest {

    private static final String COUNT_ACTIVE = "SELECT COUNT(*) FROM products WHERE is_active = ?";
    private static final String COUNT_ACTIVE_WITHOUT_PRICE =
            "SELECT COUNT(*) FROM products WHERE is_active = ? AND price <= 0";

    @Test(groups = {"smoke", "regression", "db"}, description = "Database is reachable for this env")
    public void verifyDatabaseIsReachable() {
        assertTrue(DbConnectionManager.isReachable(), "DB reachable for env " + ConfigReader.environment().key());
    }

    @Test(groups = {"smoke", "regression", "db"}, description = "Catalogue has 6 active products")
    public void verifySixActiveProducts() {
        Long active = DbQueryExecutor.queryForValue(COUNT_ACTIVE, Long.class, true);

        assertEquals(active, Long.valueOf(6), "Active products");
    }

    @Test(groups = {"regression", "db"}, description = "No active product has a zero or negative price")
    public void verifyNoActiveProductWithoutPrice() {
        Long invalid = DbQueryExecutor.queryForValue(COUNT_ACTIVE_WITHOUT_PRICE, Long.class, true);

        assertEquals(invalid, Long.valueOf(0), "Active products with price <= 0");
    }
}
