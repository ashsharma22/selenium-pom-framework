package com.automation.framework.listeners;

import org.testng.annotations.Test;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** Framework self-test for RetryAnalyzer (group "framework"). Offline. */
public class RetryAnalyzerTest {

    @Test(groups = "framework")
    public void verifyOneRetryThenStop() {
        RetryAnalyzer analyzer = new RetryAnalyzer(1);
        assertTrue(analyzer.canRetry(), "1st failure → retry");
        assertFalse(analyzer.canRetry(), "2nd failure → real failure");
    }

    @Test(groups = "framework")
    public void verifyZeroMeansNoRetry() {
        assertFalse(new RetryAnalyzer(0).canRetry(), "retry.max.count=0 → never retry");
    }

    @Test(groups = "framework")
    public void verifyNegativeTreatedAsZero() {
        assertFalse(new RetryAnalyzer(-1).canRetry(), "Negative config → no retry");
    }
}
