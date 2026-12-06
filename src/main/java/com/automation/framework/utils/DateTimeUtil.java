package com.automation.framework.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * File 10. DateTimeUtil – one place for dates and timestamps.
 *
 * Purpose  : unique file names (reports, screenshots, logs) and dates for test data (API bookings).
 * Used by  : ExtentManager, ScreenshotUtil, TestDataFactory, API tests
 *
 * Logic:
 *   1. Keep the common patterns as constants, so every class uses the same format.
 *   2. Build a DateTimeFormatter from the pattern (thread-safe, English month names).
 *   3. now(pattern)        → current date-time as text.
 *   4. timestamp()         → "20261206_091530_123" – safe in file names, sorts by time.
 *   5. dateAfterDays(days) → "2026-12-08" – today + days (negative = past).
 * Key line : LocalDateTime.now(ZONE).format(formatter(pattern));
 *
 * Trick to remember : "java.time is immutable, so it's thread-safe – never SimpleDateFormat."
 */
public final class DateTimeUtil {

    public static final String FILE_TIMESTAMP = "yyyyMMdd_HHmmss_SSS";   // 20261206_091530_123
    public static final String ISO_DATE = "yyyy-MM-dd";                  // 2026-12-06 (API dates)
    public static final String DISPLAY = "dd-MMM-yyyy HH:mm:ss";         // 06-Dec-2026 09:15:30 (reports)

    private static final ZoneId ZONE = ZoneId.systemDefault();

    private DateTimeUtil() {
        // utility class – no objects
    }

    /** Current date-time in any pattern, e.g. now(DISPLAY) → "06-Dec-2026 09:15:30". */
    public static String now(String pattern) {
        return LocalDateTime.now(ZONE).format(formatter(pattern));      // ★ KEY LOGIC – immutable, thread-safe
    }

    /** File-name-safe timestamp, e.g. "20261206_091530_123". */
    public static String timestamp() {
        return now(FILE_TIMESTAMP);
    }

    /** Today + days as yyyy-MM-dd, e.g. dateAfterDays(2) → "2026-12-08"; negative = past. */
    public static String dateAfterDays(int days) {
        return dateAfterDays(days, ISO_DATE);
    }

    /** Today + days in any pattern. */
    public static String dateAfterDays(int days, String pattern) {
        return LocalDate.now(ZONE).plusDays(days).format(formatter(pattern));
    }

    private static DateTimeFormatter formatter(String pattern) {
        if (pattern == null || pattern.isBlank()) {
            throw new IllegalArgumentException("Date pattern must not be blank");
        }
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH);     // "Dec", not the PC's language
    }
}