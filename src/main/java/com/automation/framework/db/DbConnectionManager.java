package com.automation.framework.db;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.config.Environment;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.pool.HikariPool;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;

/**
 * File 18. DbConnectionManager – one HikariCP connection pool for the whole run.
 *
 * Purpose  : hand out pooled MySQL connections; tests borrow and return, never open their own.
 * Safety   : password via getSecret() (never logged); every connection read-only on UAT.
 * Used by  : DbQueryExecutor (File 19), BaseTest @AfterSuite → shutdown() (File 23)
 *
 * Logic:
 *   1. The pool is created lazily – on the first getConnection() – so UI-only runs never touch MySQL.
 *   2. Double-checked locking + volatile → exactly one pool, even when parallel threads ask at once.
 *   3. createPool() reads url, user, ENC password, pool size and timeout from config; DB down → fail fast.
 *   4. getConnection() borrows; the caller closes it with try-with-resources → back to the pool.
 * Key line : if (local == null) { synchronized (...) { if (pool == null) pool = createPool(); } }
 *
 * Trick to remember : "Borrow, use, give back – try-with-resources returns it to the pool."
 */
public final class DbConnectionManager {

    private static final Logger LOG = LogManager.getLogger(DbConnectionManager.class);

    private static final int VALID_CHECK_SECONDS = 2;

    // 🔒 volatile: a thread that sees a non-null pool also sees it fully built
    private static volatile HikariDataSource pool;

    private DbConnectionManager() {
        // utility class – no objects
    }

    /** Borrows a pooled connection. Always use try-with-resources: close() returns it to the pool. */
    public static Connection getConnection() {
        try {
            return pool().getConnection();
        } catch (SQLException e) {
            throw new IllegalStateException("No DB connection free within " + ConfigReader.getInt("db.connection.timeout")
                    + " s – is every connection closed after use? " + e.getMessage(), e);
        }
    }

    /** true if MySQL answers within 2 seconds – for the DB smoke check. */
    public static boolean isReachable() {
        try (Connection connection = getConnection()) {
            return connection.isValid(VALID_CHECK_SECONDS);
        } catch (SQLException | IllegalStateException e) {
            LOG.warn("DB not reachable: {}", e.getMessage());
            return false;
        }
    }

    /** Closes the pool (BaseTest @AfterSuite). The next getConnection() would start a new one. */
    public static synchronized void shutdown() {
        if (pool != null) {
            pool.close();
            pool = null;
            LOG.info("DB pool closed");
        }
    }

    /** Double-checked locking: the lock is taken only while the pool doesn't exist yet. */
    private static HikariDataSource pool() {
        HikariDataSource local = pool;                                  // 1️⃣ first check – no lock
        if (local == null) {
            synchronized (DbConnectionManager.class) {
                local = pool;                                           // 2️⃣ second check – inside the lock
                if (local == null) {
                    local = createPool();                               // ★ KEY LOGIC – created exactly once
                    pool = local;
                }
            }
        }
        return local;
    }

    private static HikariDataSource createPool() {
        Environment env = ConfigReader.environment();
        HikariConfig config = new HikariConfig();
        config.setPoolName("qa-" + env.key());
        config.setJdbcUrl(ConfigReader.get("db.url"));
        config.setUsername(ConfigReader.get("db.user"));
        config.setPassword(ConfigReader.getSecret("db.password"));     // 🔓 plain text in memory only
        config.setMaximumPoolSize(ConfigReader.getInt("db.pool.size"));
        config.setConnectionTimeout(Duration.ofSeconds(ConfigReader.getInt("db.connection.timeout")).toMillis());
        config.setReadOnly(env.isReadOnly());                          // 🔒 UAT: MySQL rejects any write

        try {
            HikariDataSource dataSource = new HikariDataSource(config);   // tests one connection on start
            LOG.info("DB pool {} started: {} as {} (max {} connections, readOnly={})", config.getPoolName(),
                    config.getJdbcUrl(), config.getUsername(), config.getMaximumPoolSize(), config.isReadOnly());
            return dataSource;
        } catch (HikariPool.PoolInitializationException e) {
            throw new IllegalStateException("Cannot connect to " + config.getJdbcUrl() + " as " + config.getUsername()
                    + ". Is MySQL running and is db.password correct? " + e.getMessage(), e);
        }
    }
}