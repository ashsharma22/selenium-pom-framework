package com.automation.framework.db;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.security.CryptoUtil;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;

/**
 * Framework self-test for DbQueryExecutor (groups "framework", "db").
 * Works on every env: dev, test and uat all have 6 active products.
 * Needs MySQL running and FW_SECRET_KEY set; otherwise the class is skipped.
 */
public class DbQueryExecutorTest {

    private static final String COUNT_BY_EMAIL = "SELECT COUNT(*) FROM customers WHERE email = ?";
    private static final String INSERT_CUSTOMER =
            "INSERT INTO customers (first_name, last_name, postal_code, email) VALUES (?, ?, ?, ?)";

    @BeforeClass(alwaysRun = true)
    public void requireSecretKey() {
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {
            throw new SkipException(CryptoUtil.KEY_ENV_VARIABLE + " is not set – DB self-test skipped");
        }
    }

    @AfterClass(alwaysRun = true)
    public void closePool() {
        DbConnectionManager.shutdown();
    }

    @Test(groups = {"framework", "db"})
    public void verifyQueryForValueCountsActiveProducts() {
        Long active = DbQueryExecutor.queryForValue(
                "SELECT COUNT(*) FROM products WHERE is_active = ?", Long.class, true);
        assertEquals(active, Long.valueOf(6), "Active products in every env");
    }

    @Test(groups = {"framework", "db"})
    public void verifyQueryForMapReadsOneRow() {
        Map<String, Object> backpack = DbQueryExecutor.queryForMap(
                "SELECT product_name, price FROM products WHERE product_name = ?", "Sauce Labs Backpack");
        assertEquals(((BigDecimal) backpack.get("price")).compareTo(new BigDecimal("29.99")), 0, "Backpack price");
    }

    @Test(groups = {"framework", "db"})
    public void verifyQueryForListKeepsOrder() {
        List<Map<String, Object>> rows = DbQueryExecutor.queryForList(
                "SELECT product_name FROM products WHERE is_active = ? ORDER BY price, product_name", true);
        assertEquals(rows.size(), 6, "Active products");
        assertEquals(rows.get(0).get("product_name"), "Sauce Labs Onesie", "Cheapest first (7.99)");
    }

    @Test(groups = {"framework", "db"},
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "Expected 1 row but got 6.*")
    public void verifyQueryForMapFailsOnManyRows() {
        DbQueryExecutor.queryForMap("SELECT product_name FROM products WHERE is_active = ?", true);
    }

    @Test(groups = {"framework", "db", "writes-data"})
    public void verifyRollbackLeavesNoData() {
        if (ConfigReader.environment().isReadOnly()) {
            throw new SkipException("writes-data test – not run on a read-only env");
        }
        String email = TestDataFactory.email();

        Long insideTransaction = DbQueryExecutor.runAndRollback(() -> {
            DbQueryExecutor.update(INSERT_CUSTOMER, "Auto", "Rollback", TestDataFactory.postcode(), email);
            return DbQueryExecutor.queryForValue(COUNT_BY_EMAIL, Long.class, email);   // same connection
        });

        assertEquals(insideTransaction, Long.valueOf(1), "Row visible inside the transaction");
        assertEquals(DbQueryExecutor.queryForValue(COUNT_BY_EMAIL, Long.class, email), Long.valueOf(0),
                "Row gone after rollback");
    }

    @Test(groups = {"framework", "db"})
    public void verifyWriteBlockedOnReadOnlyEnv() {
        if (!ConfigReader.environment().isReadOnly()) {
            throw new SkipException("Only meaningful on a read-only env – run with -Denv=uat");
        }
        assertThrows(IllegalStateException.class, () -> DbQueryExecutor.update(
                INSERT_CUSTOMER, "Auto", "Blocked", "560001", TestDataFactory.email()));
    }
}