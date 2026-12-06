package com.automation.framework.db;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.security.CryptoUtil;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for DbConnectionManager (groups "framework", "db").
 * Needs MySQL running and FW_SECRET_KEY set; otherwise the class is skipped.
 * (Self-tests may use plain JDBC; real DB tests go through DbQueryExecutor – File 19.)
 */
public class DbConnectionManagerTest {

    private static final int MORE_THAN_POOL_SIZE = 20;                  // pool size is 5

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
    public void verifyConnectedToEnvSchema() throws SQLException {
        try (Connection connection = DbConnectionManager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT DATABASE()")) {
            assertTrue(result.next(), "One row expected");
            assertEquals(result.getString(1), "qa_" + ConfigReader.environment().key(), "Schema for this env");
        }
    }

    @Test(groups = {"framework", "db"})
    public void verifyReadOnlyMatchesEnvironment() throws SQLException {
        try (Connection connection = DbConnectionManager.getConnection()) {
            assertEquals(connection.isReadOnly(), ConfigReader.environment().isReadOnly(),
                    "Connections are read-only on UAT only");
        }
    }

    @Test(groups = {"framework", "db"})
    public void verifyClosedConnectionsGoBackToPool() throws SQLException {
        for (int i = 1; i <= MORE_THAN_POOL_SIZE; i++) {
            try (Connection connection = DbConnectionManager.getConnection()) {   // 🔁 borrow → return
                assertTrue(connection.isValid(2), "Connection " + i + " should be valid");
            }
        }
    }

    @Test(groups = {"framework", "db"})
    public void verifyIsReachable() {
        assertTrue(DbConnectionManager.isReachable(), "MySQL should be reachable");
    }
}