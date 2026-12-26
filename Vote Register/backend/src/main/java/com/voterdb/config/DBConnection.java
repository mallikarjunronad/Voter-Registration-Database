package com.voterdb.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to the MySQL 8 database (voter_db).
 * Reads URL, username, and password from environment variables first
 * (DB_URL, DB_USER, DB_PASSWORD), falling back to db.properties on the classpath.
 */
public final class DBConnection {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final Properties PROPERTIES = new Properties();

    static {
        loadProperties();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                "MySQL JDBC Driver (mysql-connector-j) not found on classpath: " + e.getMessage()
            );
        }
    }

    private DBConnection() {
        // Utility class
    }

    private static void loadProperties() {
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (in != null) {
                PROPERTIES.load(in);
                return;
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load " + PROPERTIES_FILE + " from classpath: " + e.getMessage());
        }

        // Fallback when running compiled classes directly without resources on classpath
        try (InputStream fileIn = new FileInputStream("backend/src/main/resources/" + PROPERTIES_FILE)) {
            PROPERTIES.load(fileIn);
        } catch (IOException ignored) {
            // Rely on environment variables if db.properties is not found
        }
    }

    private static String getSetting(String envKey, String propKey) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }
        String propValue = PROPERTIES.getProperty(propKey);
        return propValue != null ? propValue.trim() : null;
    }

    /**
     * Opens and returns a new JDBC Connection to voter_db.
     */
    public static Connection getConnection() throws SQLException {
        String url = getSetting("DB_URL", "db.url");
        String user = getSetting("DB_USER", "db.user");
        String password = getSetting("DB_PASSWORD", "db.password");

        if (url == null || url.isBlank()) {
            throw new SQLException("Database URL is missing. Configure db.url in db.properties or set DB_URL.");
        }
        if (user == null || user.isBlank()) {
            throw new SQLException("Database username is missing. Configure db.user in db.properties or set DB_USER.");
        }
        return DriverManager.getConnection(url, user, password == null ? "" : password);
    }

    /**
     * Returns the configured JDBC URL (useful for startup diagnostics).
     */
    public static String getUrl() {
        return getSetting("DB_URL", "db.url");
    }

    /**
     * Tests whether a database connection can be established right now.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
