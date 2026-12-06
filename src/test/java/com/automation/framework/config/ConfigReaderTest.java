package com.automation.framework.config;

import com.automation.framework.security.CryptoUtil;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for ConfigReader (group "framework").
 * Works for any env: run with no -Denv (TEST) or with -Denv=dev / -Denv=uat.
 */
public class ConfigReaderTest {

    @Test(groups = "framework")
    public void verifyEnvironmentMatchesCurrent() {
        assertEquals(ConfigReader.environment(), Environment.current(), "Environment used by ConfigReader");
    }

    @Test(groups = "framework")
    public void verifyEnvFileIsLoaded() {
        String expectedSchema = "qa_" + ConfigReader.environment().key();
        assertTrue(ConfigReader.get("db.url").endsWith(expectedSchema),
                "db.url should point to " + expectedSchema);
    }

    @Test(groups = "framework")
    public void verifyCommonValueIsRead() {
        assertTrue(ConfigReader.getInt("timeout.explicit") > 0, "timeout.explicit must be positive");
        assertEquals(ConfigReader.get("jira.project.key"), "ECOM", "Jira project key from common.properties");
    }

    @Test(groups = "framework")
    public void verifyDefaultIsUsedForMissingKey() {
        assertEquals(ConfigReader.get("no.such.key", "fallback"), "fallback", "Default for a missing key");
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "Missing config key 'no.such.key'.*")
    public void verifyMissingRequiredKeyFailsFast() {
        ConfigReader.get("no.such.key");
    }

    @Test(groups = "framework")
    public void verifySecretsAreEncryptedAndDecrypt() {
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {
            throw new SkipException(CryptoUtil.KEY_ENV_VARIABLE + " is not set – skipping the secret check");
        }
        assertTrue(ConfigReader.get("db.password").startsWith("ENC("), "db.password must be stored encrypted");
        String plain = ConfigReader.getSecret("db.password");          // never print it
        assertTrue(!plain.isBlank() && !plain.startsWith("ENC("), "db.password should decrypt to plain text");
    }
}