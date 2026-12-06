package com.automation.framework.security;

import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

/** Framework self-test for CryptoUtil (group "framework"). Uses its own throw-away key. */
public class CryptoUtilTest {

    private final String key = CryptoUtil.generateKey();

    @Test(groups = "framework")
    public void verifyEncryptThenDecryptReturnsOriginal() {
        String encrypted = CryptoUtil.encrypt("secret_sauce", key);
        assertTrue(CryptoUtil.isEncrypted(encrypted), "Output should be wrapped in ENC(...)");
        assertEquals(CryptoUtil.decrypt(encrypted, key), "secret_sauce", "Round trip");
    }

    @Test(groups = "framework")
    public void verifySameTextEncryptsDifferentlyEachTime() {
        assertNotEquals(CryptoUtil.encrypt("secret_sauce", key), CryptoUtil.encrypt("secret_sauce", key),
                "Random IV should give a different ENC value each time");
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "Could not decrypt: wrong.*")
    public void verifyWrongKeyFails() {
        String encrypted = CryptoUtil.encrypt("secret_sauce", key);
        CryptoUtil.decrypt(encrypted, CryptoUtil.generateKey());
    }

    @Test(groups = "framework", expectedExceptions = IllegalStateException.class)
    public void verifyTamperedValueFails() {
        String encrypted = CryptoUtil.encrypt("secret_sauce", key);
        char original = encrypted.charAt(10);
        String tampered = encrypted.substring(0, 10) + (original == 'A' ? 'B' : 'A') + encrypted.substring(11);
        CryptoUtil.decrypt(tampered, key);
    }

    @Test(groups = "framework")
    public void verifyIsEncryptedDetectsFormat() {
        assertTrue(CryptoUtil.isEncrypted("ENC(abc)"), "ENC(...) value");
        assertFalse(CryptoUtil.isEncrypted("secret_sauce"), "Plain value");
        assertFalse(CryptoUtil.isEncrypted(null), "null value");
    }
}