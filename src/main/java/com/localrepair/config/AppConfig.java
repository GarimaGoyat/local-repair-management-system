package com.localrepair.config;

import com.localrepair.exception.AppException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads database settings from config/database.properties in the project folder.
 */
public final class AppConfig {

    private static Properties databaseProperties;

    private AppConfig() {
    }

    public static Properties getDatabaseProperties() {
        if (databaseProperties == null) {
            databaseProperties = load();
        }
        return databaseProperties;
    }

    private static Properties load() {
        Properties properties = new Properties();
        Path external = Path.of("config", "database.properties");
        try {
            if (Files.exists(external)) {
                try (Reader reader = Files.newBufferedReader(external, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
            } else {
                try (InputStream input = AppConfig.class.getResourceAsStream("/config/database.properties")) {
                    if (input == null) {
                        throw new AppException("Database configuration was not found. Create config/database.properties.");
                    }
                    try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                        properties.load(reader);
                    }
                }
            }
        } catch (IOException ex) {
            throw new AppException("Could not read config/database.properties.", ex);
        }

        Path localOverride = Path.of("config", "database.local.properties");
        if (Files.exists(localOverride)) {
            try (Reader reader = Files.newBufferedReader(localOverride, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException ex) {
                throw new AppException("Could not read config/database.local.properties.", ex);
            }
        }

        require(properties, "DB_URL");
        require(properties, "DB_USER");
        if (!properties.containsKey("DB_PASSWORD")) {
            properties.setProperty("DB_PASSWORD", "");
        }
        properties.setProperty("DB_URL", properties.getProperty("DB_URL").trim());
        properties.setProperty("DB_USER", properties.getProperty("DB_USER").trim());
        return properties;
    }

    private static void require(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new AppException("Missing " + key + " in config/database.properties.");
        }
    }
}
