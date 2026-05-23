package com.eventflow.dao;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton database connection manager.
 * Reads credentials from /db.properties on the classpath.
 *
 * To update password: edit src/main/resources/db.properties then recompile.
 * OR pass: -Ddb.password=yourpassword when running.
 */
public class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    // Config loaded from db.properties
    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;

    static {
        Properties props = new Properties();
        try (InputStream is = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (Exception e) {
            System.err.println("[DB] Could not load db.properties: " + e.getMessage());
        }

        String host     = props.getProperty("db.host",     "localhost");
        String port     = props.getProperty("db.port",     "330");
        String name     = props.getProperty("db.name",     "event_approval_db");
        String user     = props.getProperty("db.user",     "root");
        String password = props.getProperty("db.password", "");

        // Allow JVM system property override: -Ddb.password=xxx
        password = System.getProperty("db.password", password);
        user     = System.getProperty("db.user",     user);

        DB_URL      = "jdbc:mysql://" + host + ":" + port + "/" + name
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                    + "&createDatabaseIfNotExist=true";
        DB_USER     = user;
        DB_PASSWORD = password;

        System.out.println("[DB] Connecting to: " + DB_URL);
    }

    private DatabaseConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("[DB] Connected successfully.");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("[DB] MySQL Driver not found.", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                "[DB] Cannot connect to MySQL.\n"
                + "Please update db.password in src/main/resources/db.properties\n"
                + "Error: " + e.getMessage(), e);
        }
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null || isConnectionClosed()) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(3)) {
                System.out.println("[DB] Re-establishing database connection...");
                connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            }
        } catch (SQLException e) {
            throw new RuntimeException("[DB] Failed to get connection: " + e.getMessage(), e);
        }
        return connection;
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error closing connection: " + e.getMessage());
        }
    }

    private static boolean isConnectionClosed() {
        try {
            return instance == null
                   || instance.connection == null
                   || instance.connection.isClosed();
        } catch (SQLException e) {
            return true;
        }
    }
}
