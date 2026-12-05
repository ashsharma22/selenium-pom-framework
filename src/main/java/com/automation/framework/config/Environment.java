package com.automation.framework.config;

import java.util.Arrays;
import java.util.Locale;

/**
 * File 7. Environment – the environment the tests run against: DEV, TEST or UAT.
 *
 * Purpose  : one place that decides the target environment and what it means
 *            (which config file to load, whether tests may write data).
 * Order    : -Denv=uat  →  ENV OS variable  →  default TEST
 * Used by  : ConfigReader (loads <env>.properties), listeners (skip writes-data on UAT)
 *
 * Logic:
 *   1. Each constant holds its key ("dev") and whether it is read-only.
 *   2. current() checks -Denv, then the ENV variable, then falls back to TEST.
 *   3. from() trims and lower-cases the text, then finds the matching constant
 *      or fails fast with a clear message.
 * Key line : return isBlank(value) ? DEFAULT : from(value);
 *
 * Trick to remember : "Flag, then OS, then default – and fail fast on a typo."
 */
public enum Environment {

    DEV("dev", false),
    TEST("test", false),
    UAT("uat", true);                                   // 🔒 UAT is read-only for tests

    private static final String PROPERTY_NAME = "env";  // -Denv=uat
    private static final String OS_VARIABLE = "ENV";    // set ENV=uat (IDE runs)
    private static final Environment DEFAULT = TEST;

    private final String key;
    private final boolean readOnly;

    Environment(String key, boolean readOnly) {
        this.key = key;
        this.readOnly = readOnly;
    }

    public String key() {
        return key;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    /** Config file for this environment, e.g. "uat.properties". */
    public String configFileName() {
        return key + ".properties";
    }

    /** Resolves the environment for this run: -Denv → ENV variable → TEST. */
    public static Environment current() {
        String value = System.getProperty(PROPERTY_NAME);       // 1️⃣ -Denv flag
        if (isBlank(value)) {
            value = System.getenv(OS_VARIABLE);                 // 2️⃣ OS variable
        }
        return isBlank(value) ? DEFAULT : from(value);          // ★ KEY LOGIC – flag wins, default last
    }

    /** Converts text like "UAT" or " uat " to UAT; fails fast on anything else. */
    public static Environment from(String value) {
        String cleaned = value.trim().toLowerCase(Locale.ROOT); // " UAT " → "uat"
        return Arrays.stream(values())
                .filter(env -> env.key.equals(cleaned))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown environment '" + value + "'. Use one of: dev, test, uat"));
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}