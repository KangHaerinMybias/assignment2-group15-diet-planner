package com.cjlu.dietplan.data;

import java.sql.*;

/** Short-lived embedded connections. A failed unit of work is always rolled back. */
public final class Database {
    private final String url;
    public Database(String url) { this.url = url; }

    @FunctionalInterface
    public interface Work<T> { T apply(Connection connection) throws SQLException; }

    public <T> T transaction(Work<T> work) {
        try (Connection c = DriverManager.getConnection(url)) {
            c.setAutoCommit(false);
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            try {
                T result = work.apply(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("The local database could not complete the request (" + ex.getSQLState() + ").", ex);
        }
    }

    public void initialize() {
        transaction(c -> {
            boolean initialized;
            try (ResultSet tables = c.getMetaData().getTables(null, "APP", "MEMBER", new String[]{"TABLE"})) {
                initialized = tables.next();
            }
            if (initialized) { Schema.upgradeRecipeCatalogue(c); Schema.upgradeMealSlots(c); }
            else Schema.create(c);
            Schema.ensureCatalog(c);
            return null;
        });
    }
}
