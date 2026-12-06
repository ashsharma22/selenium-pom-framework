package com.automation.framework.db;

import com.automation.framework.data.TestDataFactory;
import org.testng.annotations.Test;

import java.util.Map;

import static org.testng.Assert.assertEquals;

/**
 * File 25b. Order write path in one transaction: insert customer + order → JOIN check → rolled back.
 * Group writes-data → removed on UAT by WritesDataInterceptor.
 */
public class OrderDbTest {

    private static final String BACKPACK = "Sauce Labs Backpack";

    private static final String INSERT_CUSTOMER =
            "INSERT INTO customers (first_name, last_name, postal_code, email) VALUES (?, ?, ?, ?)";

    private static final String INSERT_ORDER = """
            INSERT INTO orders (customer_id, product_id, quantity)
            SELECT c.customer_id, p.product_id, ?
            FROM customers c, products p
            WHERE c.email = ? AND p.product_name = ?""";

    private static final String ORDER_BY_EMAIL = """
            SELECT c.email, p.product_name, o.quantity, o.order_status
            FROM orders o
            JOIN customers c ON c.customer_id = o.customer_id
            JOIN products  p ON p.product_id  = o.product_id
            WHERE c.email = ?""";

    private static final String COUNT_CUSTOMERS_BY_EMAIL = "SELECT COUNT(*) FROM customers WHERE email = ?";

    @Test(groups = {"regression", "db", "writes-data"}, description = "Order is saved with its customer and product")
    public void verifyOrderSavedWithCustomerAndProduct() {
        String email = TestDataFactory.email();                                 // AUTO_… unique, safety-net marker

        Map<String, Object> order = DbQueryExecutor.runAndRollback(() -> {
            DbQueryExecutor.update(INSERT_CUSTOMER, TestDataFactory.firstName(), TestDataFactory.lastName(),
                    TestDataFactory.postcode(), email);
            DbQueryExecutor.update(INSERT_ORDER, 2, email, BACKPACK);
            return DbQueryExecutor.queryForMap(ORDER_BY_EMAIL, email);         // ★ same connection – sees the inserts
        });

        assertEquals(order, Map.of("email", email, "product_name", BACKPACK, "quantity", 2, "order_status", "PLACED"),
                "Order row joined with customer and product");
        assertEquals(DbQueryExecutor.queryForValue(COUNT_CUSTOMERS_BY_EMAIL, Long.class, email), Long.valueOf(0),
                "Rolled back – no test data left");
    }
}
