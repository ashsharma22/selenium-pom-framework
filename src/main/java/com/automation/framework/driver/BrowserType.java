package com.automation.framework.driver;

import com.automation.framework.config.ConfigReader;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * File 11. BrowserType – the browsers this framework can run: CHROME and EDGE.
 *
 * Purpose  : one type-safe list of supported browsers; a typo fails at the start of the run.
 * Order    : -Dbrowser=edge  →  <env>.properties  →  common.properties (resolved by ConfigReader)
 * Used by  : DriverFactory (switch on the enum), BaseTest / reports (browser name)
 *
 * Logic:
 *   1. Each constant holds its key ("chrome", "edge").
 *   2. current() asks ConfigReader for "browser" – ConfigReader already applies -D → env → common.
 *   3. from() trims and lower-cases the text, then finds the matching constant
 *      or fails fast, listing the supported browsers.
 * Key line : return from(ConfigReader.get(CONFIG_KEY));
 *
 * Trick to remember : "Config picks it, enum checks it, factory builds it."
 */
public enum BrowserType {

    CHROME("chrome"),
    EDGE("edge");                                           // ➕ new browser = new constant + one case in DriverFactory

    private static final String CONFIG_KEY = "browser";    // -Dbrowser=edge or browser= in common.properties

    private final String key;

    BrowserType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    /** Browser for this run: -Dbrowser → <env>.properties → common.properties (via ConfigReader). */
    public static BrowserType current() {
        return from(ConfigReader.get(CONFIG_KEY));          // ★ KEY LOGIC – config picks the value, enum validates it
    }

    /** Converts text like "Edge" or " CHROME " to a constant; fails fast on anything else. */
    public static BrowserType from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Browser must not be blank. Use one of: " + supportedKeys());
        }
        String cleaned = value.trim().toLowerCase(Locale.ROOT);    // " EDGE " → "edge"
        return Arrays.stream(values())
                .filter(browser -> browser.key.equals(cleaned))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported browser '" + value + "'. Use one of: " + supportedKeys()));
    }

    /** "chrome, edge" – built from values(), so a new constant appears in the message automatically. */
    private static String supportedKeys() {
        return Arrays.stream(values())
                .map(BrowserType::key)
                .collect(Collectors.joining(", "));
    }
}