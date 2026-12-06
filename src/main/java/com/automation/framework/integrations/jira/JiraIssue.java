package com.automation.framework.integrations.jira;

/** A Jira issue as the framework needs it: key (ECOM-12), summary and status name (To Do, Done…). */
public record JiraIssue(String key, String summary, String status) {
}
