package com.automation.framework.data.models;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.DataRow;

/**
 * File 25. LoginData – one row of ui/login-negative.json.
 * "<valid>" in JSON means "this env's real password" – the secret itself never goes in test data.
 */
public record LoginData(String id, String description, String username, String password, String expectedError)
        implements DataRow {

    public static final String VALID_PASSWORD = "<valid>";

    /** "<valid>" → decrypted ui.password; anything else ("", "wrong_pass") exactly as written. */
    public String resolvedPassword() {
        return VALID_PASSWORD.equals(password) ? ConfigReader.getSecret("ui.password") : password;   // ★ KEY LOGIC
    }

    @Override
    public String toString() {
        return id + " – " + description;                           // test names and messages – no password
    }
}
