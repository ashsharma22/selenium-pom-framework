package com.automation.framework.utils;

import org.testng.annotations.Test;

import java.time.LocalDate;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Framework self-test for DateTimeUtil (group "framework"). */
public class DateTimeUtilTest {

    @Test(groups = "framework")
    public void verifyTimestampFormat() {
        String stamp = DateTimeUtil.timestamp();
        assertTrue(stamp.matches("\\d{8}_\\d{6}_\\d{3}"), "Expected yyyyMMdd_HHmmss_SSS but was " + stamp);
    }

    @Test(groups = "framework")
    public void verifyDateAfterDays() {
        assertEquals(DateTimeUtil.dateAfterDays(0), LocalDate.now().toString(), "Today");
        assertEquals(DateTimeUtil.dateAfterDays(2), LocalDate.now().plusDays(2).toString(), "Today + 2");
        assertEquals(DateTimeUtil.dateAfterDays(-1), LocalDate.now().minusDays(1).toString(), "Yesterday");
    }

    @Test(groups = "framework")
    public void verifyDisplayPatternUsesEnglishMonth() {
        assertTrue(DateTimeUtil.now(DateTimeUtil.DISPLAY).matches("\\d{2}-[A-Z][a-z]{2}-\\d{4} \\d{2}:\\d{2}:\\d{2}"),
                "Expected dd-MMM-yyyy HH:mm:ss");
    }

    @Test(groups = "framework", expectedExceptions = IllegalArgumentException.class)
    public void verifyBlankPatternFails() {
        DateTimeUtil.now(" ");
    }
}