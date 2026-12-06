package com.automation.framework.security;

import java.util.Scanner;

/**
 * File 9. EncryptTool – one-time helper you run from IntelliJ (not used by tests).
 *
 *   Program argument "key"  → prints a NEW FW_SECRET_KEY.
 *   No argument             → asks for a value, prints its ENC(...) form (needs FW_SECRET_KEY set).
 *
 * The plain value is never stored; only the ENC(...) text goes into the properties file.
 */
public final class EncryptTool {

    private EncryptTool() {
        // run main() only
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("key")) {
            System.out.println("New " + CryptoUtil.KEY_ENV_VARIABLE + " (keep it safe, never commit it):");
            System.out.println(CryptoUtil.generateKey());
            return;
        }

        String key = CryptoUtil.keyFromEnvironment();
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Value to encrypt: ");
            String plain = scanner.nextLine();
            if (plain.isBlank()) {
                System.out.println("Nothing to encrypt.");
                return;
            }
            String encrypted = CryptoUtil.encrypt(plain, key);
            boolean roundTripOk = CryptoUtil.decrypt(encrypted, key).equals(plain);   // self-check

            System.out.println("Paste this into the properties file:");
            System.out.println(encrypted);
            System.out.println("Round-trip check: " + (roundTripOk ? "OK" : "FAILED"));
        }
    }
}