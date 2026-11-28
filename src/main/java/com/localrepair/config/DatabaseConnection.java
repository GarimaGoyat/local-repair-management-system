package com.localrepair.config;

import com.localrepair.util.LoggerUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections. Screens and services never build the JDBC URL themselves.
 */
public final class DatabaseConnection {

    private static boolean driverLoaded;

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        loadDriver();
        Properties config = AppConfig.getDatabaseProperties();
        String url = config.getProperty("DB_URL");
        String user = config.getProperty("DB_USER");
        String password = config.getProperty("DB_PASSWORD");
        if (password == null) {
            password = "";
        }
        DriverManager.setLoginTimeout(8);
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException ex) {
            LoggerUtil.error("Database connection failed", ex);
            throw new SQLException(explain(ex), ex);
        }
    }

    private static void loadDriver() throws SQLException {
        if (driverLoaded) {
            return;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            driverLoaded = true;
        } catch (ClassNotFoundException ex) {
            throw new SQLException("MySQL JDBC driver was not found. Start the app with Maven so dependencies are available.", ex);
        }
    }

    private static String explain(SQLException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("Access denied")) {
            return "MySQL rejected the username or password. Open config/database.properties and set DB_PASSWORD to your MySQL root password, then restart the application.";
        }
        if (message.contains("Communications link failure") || message.contains("Connection refused")) {
            return "MySQL is not reachable at 127.0.0.1 port 3306. Start the MySQL80 service and try again.";
        }
        if (message.contains("Unknown database")) {
            return "The database local_repair_db does not exist yet. Open database/database.sql in MySQL Workbench and execute it.";
        }
        return "Could not connect to MySQL. " + message;
    }
}
