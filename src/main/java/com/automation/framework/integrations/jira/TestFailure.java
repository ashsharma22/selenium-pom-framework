package com.automation.framework.integrations.jira;

import java.nio.file.Path;

/**
 * File 21a. TestFailure – what the listener hands to the reporter (plain data, no TestNG types).
 *
 * @param testId       stable id: "LoginTest.verifyLockedOut" (+ data row id) – becomes the Jira fingerprint
 * @param testName     readable name for the summary
 * @param errorMessage throwable.getMessage() – may be null
 * @param stackTrace   full stack trace text
 * @param screenshot   PNG from ScreenshotUtil, or null (API / DB tests)
 */
public record TestFailure(String testId, String testName, String errorMessage, String stackTrace, Path screenshot) {

    /** First line of the error, never blank – used in the summary and comments. */
    public String firstErrorLine() {
        if (errorMessage == null || errorMessage.isBlank()) {
            return "No error message";
        }
        return errorMessage.strip().lines().findFirst().orElse("No error message");
    }
}
