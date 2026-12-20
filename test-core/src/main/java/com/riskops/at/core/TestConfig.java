package com.riskops.at.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

public final class TestConfig {

    private static final Properties PROPS = load();

    private TestConfig() {
    }

    private static Properties load() {
        String env = System.getProperty("test.env", "dev");
        Properties props = new Properties();
        String path = "config/" + env + ".properties";
        try (InputStream in = TestConfig.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing config file on classpath: " + path);
            }
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return props;
    }

    public static String get(String key) {
        String value = System.getProperty(key);
        if (value != null) {
            return value;
        }
        value = System.getenv(key.replace('.', '_').replace('-', '_').toUpperCase());
        if (value != null) {
            return value;
        }
        return PROPS.getProperty(key);
    }

    public static String require(String key) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required config: " + key);
        }
        return value;
    }

    public static String get(String key, String defaultValue) {
        String value = get(key);
        return value == null ? defaultValue : value;
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public static String baseUrl() {
        return require("app.base-url");
    }

    public static String apiBaseUrl() {
        return require("api.base-url");
    }
}