package com.automation.framework.config;

import com.automation.framework.security.CryptoUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/**
 * File 8. ConfigReader – the only class that reads configuration.
 *
 * Purpose  : load common.properties, then <env>.properties on top, and hand out typed values.
 * Order    : -Dkey on the command line  →  <env>.properties  →  common.properties
 * Used by  : DriverFactory, BasePage (timeouts), ApiClient, DbConnectionManager, JiraClient, BaseTest
 * Secrets  : getSecret() decrypts ENC(...) values with FW_SECRET_KEY (File 9). Never log the result.
 *
 * Logic:
 *   1. Work out the environment once (Environment.current()).
 *   2. Load common.properties, then the env file into the SAME Properties object,
 *      so an env value overwrites the common value with the same key.
 *   3. On every get(): a -Dkey system property wins, otherwise the merged file value.
 *   4. Missing or badly typed value → fail fast with a message that names the key and the file.
 * Key line : loadInto(merged, CONFIG_FOLDER + ENVIRONMENT.configFileName());
 *
 * Trick to remember : "Common first, env on top, -D on top of everything."
 */
public final class ConfigReader {

    private static final String CONFIG_FOLDER = "config/";
    private static final String COMMON_FILE = "common.properties";

    // ⚠️ Order matters: ENVIRONMENT must be set before PROPERTIES, because load() uses it
    private static final Environment ENVIRONMENT = Environment.current();
    private static final Properties PROPERTIES = load();

    private ConfigReader() {
        // utility class – no objects
    }

    public static Environment environment() {
        return ENVIRONMENT;
    }

    /** Required value – fails fast if the key is missing or blank. */
    public static String get(String key) {
        String value = lookup(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing config key '" + key + "' for env '" + ENVIRONMENT.key()
                    + "'. Add it to " + COMMON_FILE + " or " + ENVIRONMENT.configFileName());
        }
        return value;
    }

    /** Optional value – returns the default if the key is missing or blank. */
    public static String get(String key, String defaultValue) {
        String value = lookup(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    /** Secret value: must be stored as ENC(...); decrypted with FW_SECRET_KEY. Never log the result. */
    public static String getSecret(String key) {
        String value = get(key);
        if (!CryptoUtil.isEncrypted(value)) {
            throw new IllegalStateException("Secret '" + key + "' must be stored as ENC(...). Run EncryptTool.");
        }
        try {
            return CryptoUtil.decrypt(value, CryptoUtil.keyFromEnvironment());   // 🔓 plain text in memory only
        } catch (IllegalStateException e) {
            throw new IllegalStateException("Secret '" + key + "': " + e.getMessage(), e);   // 🔎 name the key
        }
    }

    public static int getInt(String key) {
        String value = get(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Config key '" + key + "' must be a whole number but was '" + value + "'", e);
        }
    }

    public static boolean getBoolean(String key) {
        String value = get(key).toLowerCase(Locale.ROOT);
        if (value.equals("true") || value.equals("false")) {
            return Boolean.parseBoolean(value);
        }
        throw new IllegalStateException(
                "Config key '" + key + "' must be true or false but was '" + value + "'");
    }

    /** -Dkey wins; otherwise the merged file value (env over common). */
    private static String lookup(String key) {
        String fromSystem = System.getProperty(key);                       // 1️⃣ -Dkey
        String value = (fromSystem != null) ? fromSystem : PROPERTIES.getProperty(key); // 2️⃣ files
        return (value == null) ? null : value.trim();
    }

    private static Properties load() {
        Properties merged = new Properties();
        loadInto(merged, CONFIG_FOLDER + COMMON_FILE);                     // shared values first
        loadInto(merged, CONFIG_FOLDER + ENVIRONMENT.configFileName());    // ★ KEY LOGIC – env overwrites common
        return merged;
    }

    private static void loadInto(Properties target, String path) {
        try (InputStream in = ConfigReader.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Config file not found on classpath: " + path);
            }
            target.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read config file: " + path, e);
        }
    }
}
