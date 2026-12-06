package com.automation.framework.security;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * File 9. CryptoUtil – encrypts and decrypts secrets with AES-256-GCM.
 *
 * Purpose  : passwords live in config as ENC(...); only someone with FW_SECRET_KEY can read them.
 * Format   : ENC( Base64( 12-byte IV + cipher text + 16-byte tag ) )
 * Used by  : ConfigReader.getSecret(), EncryptTool
 *
 * Logic (encrypt):
 *   1. Make a fresh random 12-byte IV.
 *   2. AES/GCM encrypts the text with the key + IV and appends an integrity tag.
 *   3. Join IV + cipher text, Base64 it, wrap in ENC(...).
 * Logic (decrypt): unwrap → Base64 decode → first 12 bytes = IV → decrypt the rest.
 *   A wrong key or a changed value fails the tag check → clear error.
 * Key line : cipher.init(mode, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
 *
 * Trick to remember : "New IV every time, IV travels in front, the tag catches tampering."
 */
public final class CryptoUtil {

    public static final String KEY_ENV_VARIABLE = "FW_SECRET_KEY";

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE_BITS = 256;
    private static final int IV_LENGTH_BYTES = 12;    // recommended IV size for GCM
    private static final int TAG_LENGTH_BITS = 128;   // integrity tag size
    private static final String PREFIX = "ENC(";
    private static final String SUFFIX = ")";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CryptoUtil() {
        // utility class – no objects
    }

    /** New random 256-bit key, Base64-encoded. Store it in FW_SECRET_KEY – never in a file. */
    public static String generateKey() {
        try {
            KeyGenerator generator = KeyGenerator.getInstance(ALGORITHM);
            generator.init(KEY_SIZE_BITS);
            return Base64.getEncoder().encodeToString(generator.generateKey().getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not generate an AES key", e);
        }
    }

    /** "secret_sauce" → "ENC(...)". Different output every call because the IV is random. */
    public static String encrypt(String plainText, String base64Key) {
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            RANDOM.nextBytes(iv);                                            // 🎲 fresh IV every time

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, toKey(base64Key),
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv));              // ★ KEY LOGIC – key + IV + tag size
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] ivPlusCipher = ByteBuffer.allocate(iv.length + cipherText.length)
                    .put(iv).put(cipherText).array();                         // IV travels in front
            return PREFIX + Base64.getEncoder().encodeToString(ivPlusCipher) + SUFFIX;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    /** "ENC(...)" → plain text. Wrong key or edited value → IllegalStateException. */
    public static String decrypt(String encryptedValue, String base64Key) {
        if (!isEncrypted(encryptedValue)) {
            throw new IllegalArgumentException("Value is not in ENC(...) format");
        }
        SecretKey key = toKey(base64Key);
        try {
            String body = encryptedValue.substring(PREFIX.length(), encryptedValue.length() - SUFFIX.length());
            ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(body));

            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);                                                  // first 12 bytes = IV
            byte[] cipherText = new byte[buffer.remaining()];
            buffer.get(cipherText);                                          // the rest = cipher text + tag

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            return new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            throw new IllegalStateException(
                    "Could not decrypt: wrong " + KEY_ENV_VARIABLE + " or the value was changed", e);
        } catch (GeneralSecurityException | IllegalArgumentException | BufferUnderflowException e) {
            throw new IllegalStateException("Could not decrypt: not a valid ENC(...) value", e);
        }
    }

    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX) && value.endsWith(SUFFIX);
    }

    /** Reads FW_SECRET_KEY from the OS / CI environment. */
    public static String keyFromEnvironment() {
        String key = System.getenv(KEY_ENV_VARIABLE);
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Environment variable " + KEY_ENV_VARIABLE + " is not set. "
                    + "Locally: setx " + KEY_ENV_VARIABLE + " \"<key>\" and restart IntelliJ. "
                    + "CI: add it as a GitHub Secret.");
        }
        return key.trim();
    }

    private static SecretKey toKey(String base64Key) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(KEY_ENV_VARIABLE + " is not valid Base64", e);
        }
        if (bytes.length != KEY_SIZE_BITS / 8) {
            throw new IllegalStateException(KEY_ENV_VARIABLE + " must be a 256-bit key (32 bytes). "
                    + "Generate one with EncryptTool.");
        }
        return new SecretKeySpec(bytes, ALGORITHM);
    }
}