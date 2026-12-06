package com.automation.framework.db;

import com.automation.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * File 19. DbQueryExecutor – the only class that runs SQL.
 *
 * Purpose  : tests pass SQL + parameters and get plain Java values back; no JDBC code in tests.
 * Safety   : PreparedStatement only (no SQL injection); writes blocked on read-only envs (UAT).
 * Used by  : ProductDbTest, OrderDbTest, UI-vs-DB price check (File 25)
 *
 * Logic:
 *   1. withConnection(): inside a transaction → reuse this thread's connection; else borrow from the pool.
 *   2. Every query is a PreparedStatement; ? placeholders bound from index 1; 30 s query timeout.
 *   3. Rows → LinkedHashMap (column order kept); single row / single value → fail fast on 0 or >1 rows.
 *   4. update / batchUpdate refuse to run on UAT.
 *   5. runInTransaction / runAndRollback: one connection, autoCommit off, held in a ThreadLocal,
 *      commit or rollback at the end, slot removed in finally.
 * Key line : TX_CONNECTION.set(connection);   // queries inside the work join this transaction
 *
 * Trick to remember : "Prepare, bind from one, map the rows – and roll back what tests create."
 */
public final class DbQueryExecutor {

    private static final Logger LOG = LogManager.getLogger(DbQueryExecutor.class);

    private static final int QUERY_TIMEOUT_SECONDS = ConfigReader.getInt("db.query.timeout");

    // 🧵 this thread's open transaction (null outside runInTransaction / runAndRollback)
    private static final ThreadLocal<Connection> TX_CONNECTION = new ThreadLocal<>();

    private DbQueryExecutor() {
        // utility class – no objects
    }

    // ===================== Reads =====================

    /** All rows; each row is a map of column label → value, in column order. */
    public static List<Map<String, Object>> queryForList(String sql, Object... params) {
        return withConnection(sql, connection -> {
            try (PreparedStatement statement = prepare(connection, sql, params);
                 ResultSet rs = statement.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columns = meta.getColumnCount();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int c = 1; c <= columns; c++) {               // JDBC columns start at 1
                        row.put(meta.getColumnLabel(c), rs.getObject(c));
                    }
                    rows.add(row);
                }
                LOG.debug("{} row(s) from: {}", rows.size(), sql);
                return rows;
            }
        });
    }

    /** Exactly one row – zero or several rows fail fast. */
    public static Map<String, Object> queryForMap(String sql, Object... params) {
        List<Map<String, Object>> rows = queryForList(sql, params);
        if (rows.size() != 1) {
            throw new IllegalStateException("Expected 1 row but got " + rows.size() + " from: " + sql);
        }
        return rows.get(0);
    }

    /** One value from one row, e.g. COUNT(*) as Long or price as BigDecimal. */
    public static <T> T queryForValue(String sql, Class<T> type, Object... params) {
        return withConnection(sql, connection -> {
            try (PreparedStatement statement = prepare(connection, sql, params);
                 ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("No row returned by: " + sql);
                }
                T value = rs.getObject(1, type);
                if (rs.next()) {
                    throw new IllegalStateException("More than one row returned by: " + sql);
                }
                return value;
            }
        });
    }

    // ===================== Writes (blocked on UAT) =====================

    /** INSERT / UPDATE / DELETE → number of rows changed. */
    public static int update(String sql, Object... params) {
        requireWritable(sql);
        return withConnection(sql, connection -> {
            try (PreparedStatement statement = prepare(connection, sql, params)) {
                int changed = statement.executeUpdate();
                LOG.info("{} row(s) changed by: {}", changed, sql);
                return changed;
            }
        });
    }

    /** Same SQL, many parameter sets, one round trip → rows changed per entry. */
    public static int[] batchUpdate(String sql, List<Object[]> rows) {
        requireWritable(sql);
        return withConnection(sql, connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
                for (Object[] row : rows) {
                    bind(statement, row);
                    statement.addBatch();
                }
                int[] changed = statement.executeBatch();
                LOG.info("Batch of {} ran: {}", changed.length, sql);
                return changed;
            }
        });
    }

    // ===================== Transactions =====================

    /** Runs the work in one transaction: commit on success, rollback on any exception. */
    public static <T> T runInTransaction(Supplier<T> work) {
        return transaction(work, true);
    }

    /** Runs the work in one transaction and ALWAYS rolls back – nothing the test writes is saved. */
    public static <T> T runAndRollback(Supplier<T> work) {
        return transaction(work, false);
    }

    private static <T> T transaction(Supplier<T> work, boolean commit) {
        if (TX_CONNECTION.get() != null) {
            throw new IllegalStateException("A transaction is already open on this thread – nesting is not supported");
        }
        try (Connection connection = DbConnectionManager.getConnection()) {
            connection.setAutoCommit(false);                            // BEGIN
            TX_CONNECTION.set(connection);                              // ★ KEY LOGIC – queries inside join it
            try {
                T result = work.get();
                if (commit) {
                    connection.commit();
                } else {
                    connection.rollback();                              // 🧹 test data never saved
                }
                LOG.info("Transaction {}", commit ? "committed" : "rolled back");
                return result;
            } catch (RuntimeException e) {
                rollback(connection, e);                                // never leave it half-done
                throw e;
            } finally {
                TX_CONNECTION.remove();                                 // Hikari resets autoCommit on return
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Transaction failed: " + e.getMessage(), e);
        }
    }

    // ===================== Helpers =====================

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    /** Inside a transaction → this thread's connection (kept open); else borrow from the pool and return it. */
    private static <T> T withConnection(String sql, SqlWork<T> work) {
        try {
            Connection tx = TX_CONNECTION.get();
            if (tx != null) {
                return work.run(tx);
            }
            try (Connection connection = DbConnectionManager.getConnection()) {
                return work.run(connection);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("SQL failed [" + sql + "]: " + e.getMessage(), e);
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
            bind(statement, params);
            return statement;
        } catch (SQLException e) {
            statement.close();                                          // don't leak it if binding fails
            throw e;
        }
    }

    private static void bind(PreparedStatement statement, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);                      // ? #1 ← params[0]
        }
    }

    private static void requireWritable(String sql) {
        if (ConfigReader.environment().isReadOnly()) {
            throw new IllegalStateException("Write blocked on read-only env '"
                    + ConfigReader.environment().key() + "': " + sql);
        }
    }

    private static void rollback(Connection connection, RuntimeException cause) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);                                     // keep the real error first
        }
    }
}