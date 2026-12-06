package com.automation.framework.integrations.jira;

import com.automation.framework.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * File 21. JiraClient – low-level Jira Cloud REST v3 client (create, search, comment, attach, get, delete).
 *
 * Purpose  : the only class that talks HTTP to Jira; knows nothing about TestNG.
 * Rules    : email + API token via getSecret (never logged); fails fast with Jira's error text –
 *            JiraBugReporter (File 21a) catches it so Jira can never fail a test.
 * Used by  : JiraBugReporter (File 21a), JiraClientTest
 *
 * Logic:
 *   1. One spec: base URL (api.atlassian.com/ex/jira/<cloudId>) + preemptive Basic auth + JSON + timeout + log filter.
 *   2. Every bug carries a fingerprint label "auto-<testId>" → findOpenBug is an exact JQL match.
 *   3. Description and comments are ADF (Jira v3 rejects plain text).
 *   4. Search uses POST /rest/api/3/search/jql (the old /search endpoint was removed).
 *   5. Attachments: multipart + "X-Atlassian-Token: no-check".
 * Key line : "labels = \"" + fingerprint(testId) + "\" AND statusCategory != Done"
 *
 * Trick to remember : "Label it, search it, comment or create – one open bug per test."
 */
public final class JiraClient implements BugTracker {

    private static final Logger LOG = LogManager.getLogger(JiraClient.class);

    private static final String API = "/rest/api/3";
    private static final String FINGERPRINT_PREFIX = "auto-";
    private static final int MAX_SUMMARY = 250;                       // Jira limit is 255
    private static final int MAX_LABEL = 255;
    private static final int MAX_CODE_BLOCK = 3000;                   // keep stack traces readable

    // 📝 method, URI, status, time – never the Authorization header or bodies
    private static final Filter LOG_FILTER = (request, response, context) -> {
        Response result = context.next(request, response);
        LOG.info("Jira {} {} → {} ({} ms)", request.getMethod(), request.getURI(), result.getStatusCode(), result.getTime());
        return result;
    };

    private final RequestSpecification spec;
    private final String projectKey;
    private final String issueType;
    private final List<String> labels;

    public JiraClient() {
        this.projectKey = ConfigReader.get("jira.project.key");
        this.issueType = ConfigReader.get("jira.issue.type");
        this.labels = csv(ConfigReader.get("jira.labels"));
        int timeoutMs = ConfigReader.getInt("api.timeout") * 1000;
        this.spec = new RequestSpecBuilder()
                .setBaseUri(ConfigReader.get("jira.base.url"))
                .setAuth(RestAssured.preemptive().basic(
                        ConfigReader.getSecret("jira.email"), ConfigReader.getSecret("jira.api.token")))   // 🔓
                .setContentType(ContentType.JSON)
                .setAccept("application/json")
                .setConfig(RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", timeoutMs)
                        .setParam("http.socket.timeout", timeoutMs)))
                .addFilter(LOG_FILTER)
                .build();
    }

    // ===================== Issues =====================

    /** Creates a Bug with the standard labels + this test's fingerprint label. Returns the key, e.g. "ECOM-12". */
    public String createBug(String testId, String summary, String description, String stackTrace) {
        List<String> allLabels = new ArrayList<>(labels);
        allLabels.add(fingerprint(testId));
        Map<String, Object> fields = Map.of(
                "project", Map.of("key", projectKey),
                "issuetype", Map.of("name", issueType),
                "summary", shorten(summary, MAX_SUMMARY),
                "description", adf(description, stackTrace),
                "labels", allLabels);
        Response response = request().body(Map.of("fields", fields)).post(API + "/issue");
        expectStatus(response, 201, "create bug");
        String key = response.jsonPath().getString("key");
        LOG.info("Jira bug {} created for {}", key, testId);
        return key;
    }

    /** Open (not Done) bug that carries this test's fingerprint label, newest first. */
    public Optional<JiraIssue> findOpenBug(String testId) {
        String jql = "project = " + projectKey + " AND labels = \"" + fingerprint(testId)
                + "\" AND statusCategory != Done ORDER BY created DESC";     // ★ KEY LOGIC – exact match, open only
        return search(jql, 1).stream().findFirst();
    }

    /** Any JQL → up to max issues (key, summary, status). */
    public List<JiraIssue> search(String jql, int max) {
        Response response = request()
                .body(Map.of("jql", jql, "fields", List.of("summary", "status"), "maxResults", max))
                .post(API + "/search/jql");
        expectStatus(response, 200, "search");
        JsonPath json = response.jsonPath();
        int count = json.getList("issues").size();
        List<JiraIssue> issues = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String item = "issues[" + i + "].";
            issues.add(new JiraIssue(json.getString(item + "key"),
                    json.getString(item + "fields.summary"), json.getString(item + "fields.status.name")));
        }
        return issues;
    }

    public JiraIssue getIssue(String key) {
        Response response = request().queryParam("fields", "summary,status").get(API + "/issue/{key}", key);
        expectStatus(response, 200, "get " + key);
        JsonPath json = response.jsonPath();
        return new JiraIssue(json.getString("key"), json.getString("fields.summary"), json.getString("fields.status.name"));
    }

    public void addComment(String key, String text) {
        Response response = request().body(Map.of("body", adf(text, null))).post(API + "/issue/{key}/comment", key);
        expectStatus(response, 201, "comment on " + key);
    }

    /** Uploads a file (e.g. the failure screenshot) to the issue. */
    public void attachFile(String key, Path file) {
        Response response = request()
                .header("X-Atlassian-Token", "no-check")                      // Jira's XSRF guard for uploads
                .contentType("multipart/form-data")
                .multiPart("file", file.toFile())
                .post(API + "/issue/{key}/attachments", key);
        expectStatus(response, 200, "attach " + file.getFileName() + " to " + key);
    }

    /** Deletes an issue – used by the self-test to clean up. Needs the "Delete issues" permission. */
    public void deleteIssue(String key) {
        Response response = request().delete(API + "/issue/{key}", key);
        expectStatus(response, 204, "delete " + key);
    }

    // ===================== Helpers =====================

    /** "LoginTest.verify login [TC 01]" → "auto-LoginTest.verify_login__TC_01_" (labels allow no spaces). */
    static String fingerprint(String testId) {
        String safe = (testId == null || testId.isBlank()) ? "unknown" : testId.replaceAll("[^A-Za-z0-9._-]", "_");
        return shorten(FINGERPRINT_PREFIX + safe, MAX_LABEL);
    }

    /** Atlassian Document Format: one paragraph per non-blank line, then an optional code block. */
    static Map<String, Object> adf(String text, String code) {
        List<Map<String, Object>> content = new ArrayList<>();
        for (String line : (text == null ? "" : text).split("\\R")) {
            if (!line.isBlank()) {
                content.add(Map.of("type", "paragraph", "content", List.of(textNode(line))));
            }
        }
        if (content.isEmpty()) {
            content.add(Map.of("type", "paragraph", "content", List.of(textNode("-"))));   // ADF text can't be empty
        }
        if (code != null && !code.isBlank()) {
            content.add(Map.of("type", "codeBlock", "content", List.of(textNode(shorten(code, MAX_CODE_BLOCK)))));
        }
        return Map.of("type", "doc", "version", 1, "content", content);
    }

    private RequestSpecification request() {
        return RestAssured.given().spec(spec);                             // fresh request per call
    }

    private static Map<String, Object> textNode(String text) {
        return Map.of("type", "text", "text", text);
    }

    private static void expectStatus(Response response, int expected, String action) {
        if (response.getStatusCode() != expected) {
            throw new IllegalStateException("Jira " + action + " failed: HTTP " + response.getStatusCode()
                    + " " + shorten(response.asString(), 500));
        }
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private static List<String> csv(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(part -> !part.isEmpty()).toList();
    }
}
