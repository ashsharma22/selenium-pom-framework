package com.automation.framework.integrations.jira;

import java.nio.file.Path;
import java.util.Optional;

/**
 * File 21a. BugTracker – what the reporter needs from a bug tracker.
 * JiraClient implements it for real runs; the self-test uses an in-memory fake (no network).
 */
public interface BugTracker {

    Optional<JiraIssue> findOpenBug(String testId);

    String createBug(String testId, String summary, String description, String stackTrace);

    void addComment(String key, String text);

    void attachFile(String key, Path file);
}
