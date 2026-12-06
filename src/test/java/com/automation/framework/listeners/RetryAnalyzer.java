package com.automation.framework.listeners;

import com.automation.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * File 24a. RetryAnalyzer – re-runs a failed test up to retry.max.count times (default 1).
 *
 * Purpose  : absorb one-off infra blips (slow page, network) without hiding real bugs.
 * Rules    : max from config (-Dretry.max.count=0 turns it off); a pass after retry is labelled flaky
 *            by TestListener; only the final failure gets a screenshot and a Jira bug.
 * Applied to every @Test by RetryTransformer – tests never set retryAnalyzer themselves.
 *
 * Key line : if (retriesDone < maxRetries) { retriesDone++; return true; }
 * Trick to remember : "Fail, retry once, still fails → it's real."
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger LOG = LogManager.getLogger(RetryAnalyzer.class);

    private final int maxRetries;
    private int retriesDone;                                       // one analyzer per test method / data row

    public RetryAnalyzer() {                                       // TestNG needs a public no-arg constructor
        this(ConfigReader.getInt("retry.max.count"));
    }

    RetryAnalyzer(int maxRetries) {
        this.maxRetries = Math.max(0, maxRetries);                 // negative config → no retry
    }

    @Override
    public boolean retry(ITestResult result) {
        if (!canRetry()) {
            return false;                                          // ❌ final failure → listener + Jira
        }
        LOG.warn("Retry {}/{} for {}: {}", retriesDone, maxRetries, result.getName(),
                String.valueOf(result.getThrowable()));
        return true;
    }

    /** true while retries are left; counts the retry it grants. */
    boolean canRetry() {
        if (retriesDone < maxRetries) {
            retriesDone++;                                         // ★ KEY LOGIC – 0 → 1 on the first failure
            return true;
        }
        return false;
    }
}
