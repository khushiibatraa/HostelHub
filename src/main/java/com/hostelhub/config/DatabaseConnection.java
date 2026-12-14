package com.hostelhub.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {
    private static final Properties SETTINGS = loadSettings();
    private DatabaseConnection() {}
    private static Properties loadSettings() {
        Properties p = new Properties();
        Path local = Path.of("src/main/resources/db.properties");
        try (InputStream in = Files.exists(local) ? Files.newInputStream(local) : DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) { throw new IllegalStateException("Could not read database configuration", e); }
        p.putIfAbsent("db.url", System.getenv().getOrDefault("HOSTELHUB_DB_URL", "jdbc:mysql://localhost:3306/hostelhub_db?serverTimezone=UTC"));
        p.putIfAbsent("db.user", System.getenv().getOrDefault("HOSTELHUB_DB_USER", "root"));
        p.putIfAbsent("db.password", System.getenv().getOrDefault("HOSTELHUB_DB_PASSWORD", ""));
        return p;
    }
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(SETTINGS.getProperty("db.url"), SETTINGS.getProperty("db.user"), SETTINGS.getProperty("db.password"));
    }
}
