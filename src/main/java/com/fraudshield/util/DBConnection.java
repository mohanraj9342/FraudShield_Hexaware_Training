package com.fraudshield.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages the shared JDBC Connection for FraudShield (S4-T2).
 */
public final class DBConnection {

    private static Connection connection;

    private DBConnection() {
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String connectionString = PropertyUtil.getPropertyString();
            connection = DriverManager.getConnection(connectionString);
        }
        return connection;
    }

    public static synchronized void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}
