package com.automation.framework.data;

import com.automation.framework.utils.DateTimeUtil;
import net.datafaker.Faker;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * File 17. TestDataFactory – fresh, unique test values created at run time.
 *
 * Purpose  : names, emails, postcodes, ids and dates that differ per run and per thread,
 *            so parallel tests never share a record. Static inputs stay in JSON (File 16).
 * Marker   : every id and email starts with AUTO_ / auto_ → leftovers can be purged.
 * Used by  : UI tests (checkout), API tests (booking dates), DB tests (customers, orders)
 *
 * Logic:
 *   1. One Faker per thread (ThreadLocal) – Datafaker doesn't promise thread-safety.
 *   2. Names: letters only ("O'Keefe" → "OKeefe"); postcode: 6-digit PIN, no leading 0.
 *   3. uniqueId(): AUTO_ + timestamp + shared AtomicInteger counter → unique across threads and runs.
 *   4. email(): built from uniqueId, on the reserved automation.test domain.
 *   5. futureDate(days): days must be ≥ 1, then DateTimeUtil.dateAfterDays.
 * Key line : MARKER + DateTimeUtil.timestamp() + "_" + String.format(Locale.ROOT, "%04d", COUNTER.incrementAndGet());
 *
 * Trick to remember : "Faker per thread, counter for all, marker on everything."
 */
public final class TestDataFactory {

    public static final String MARKER = "AUTO_";                 // cleanup: WHERE email LIKE 'auto\_%'
    public static final String EMAIL_DOMAIN = "automation.test"; // reserved .test TLD – mail never delivered

    // 🧵 one Faker per thread; created on the thread's first get()
    private static final ThreadLocal<Faker> FAKER = ThreadLocal.withInitial(() -> new Faker(Locale.ENGLISH));

    // 🔢 shared by all threads; atomic, so no two calls get the same number
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestDataFactory() {
        // utility class – no objects
    }

    /** Random first name, letters only, e.g. "Asha". */
    public static String firstName() {
        return lettersOnly(FAKER.get().name().firstName(), "Asha");
    }

    /** Random last name, letters only, e.g. "OKeefe". */
    public static String lastName() {
        return lettersOnly(FAKER.get().name().lastName(), "Rao");
    }

    /** 6-digit Indian PIN code, first digit never 0, e.g. "560034". */
    public static String postcode() {
        return String.valueOf(FAKER.get().number().numberBetween(100_000, 1_000_000));   // max is exclusive
    }

    /** Unique across threads and runs, e.g. "AUTO_20261206_161530_123_0007". */
    public static String uniqueId() {
        return MARKER + DateTimeUtil.timestamp() + "_"
                + String.format(Locale.ROOT, "%04d", COUNTER.incrementAndGet());   // ★ KEY LOGIC – atomic counter
    }

    /** Unique email on a reserved test domain, e.g. "auto_20261206_161530_123_0008@automation.test". */
    public static String email() {
        return uniqueId().toLowerCase(Locale.ROOT) + "@" + EMAIL_DOMAIN;
    }

    /** Today + days as yyyy-MM-dd; days must be at least 1. */
    public static String futureDate(int days) {
        if (days < 1) {
            throw new IllegalArgumentException("futureDate needs days >= 1 but was " + days);
        }
        return DateTimeUtil.dateAfterDays(days);
    }

    /** "O'Keefe" → "OKeefe"; falls back if nothing is left. */
    private static String lettersOnly(String text, String fallback) {
        String cleaned = text.replaceAll("[^A-Za-z]", "");
        return cleaned.isEmpty() ? fallback : cleaned;
    }
}