package com.automation.framework.api;

import com.automation.framework.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.http.Method;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;

/**
 * File 20. ApiClient – generic HTTP layer on RestAssured (the API twin of BasePage).
 *
 * Purpose  : one place for base URL, JSON headers, timeout, logging and auth; services and tests
 *            call get/post/put/patch/delete and receive a Response.
 * Rules    : no assertions (tests decide pass/fail), no static RestAssured state, never log bodies or tokens.
 * Used by  : BookingApi (File 20a), API tests (File 25)
 *
 * Logic:
 *   1. buildSpec(): base URL + JSON content type/accept + timeout + log filter (+ token cookie if given).
 *   2. Every call: RestAssured.given().spec(baseSpec) → a fresh request → add body → send.
 *   3. withAuthToken(token) returns a NEW client with Cookie: token=<token>; the original is unchanged.
 *   4. The log filter records method, URI, status and time only.
 * Key line : RequestSpecification request = RestAssured.given().spec(baseSpec);
 *
 * Trick to remember : "Spec once, fresh request every call, return the Response – let the test judge."
 */
public final class ApiClient {

    private static final Logger LOG = LogManager.getLogger(ApiClient.class);

    // Restful-Booker sends the token as a cookie; most APIs use "Authorization: Bearer <token>" – change only here
    private static final String TOKEN_COOKIE = "token";

    // 📝 method, URI, status, time – never headers or bodies (they carry tokens and passwords)
    private static final Filter LOG_FILTER = (request, response, context) -> {
        Response result = context.next(request, response);
        LOG.info("{} {} → {} ({} ms)", request.getMethod(), request.getURI(), result.getStatusCode(), result.getTime());
        return result;
    };

    private final RequestSpecification baseSpec;

    /** Client without auth. */
    public ApiClient() {
        this.baseSpec = buildSpec(null);
    }

    private ApiClient(String token) {
        this.baseSpec = buildSpec(token);
    }

    /** New client that sends the auth token; this client is not changed. */
    public ApiClient withAuthToken(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Auth token must not be blank");
        }
        return new ApiClient(token);
    }

    // ===================== HTTP methods =====================

    /** get("/booking/{id}", 12) → GET /booking/12 */
    public Response get(String path, Object... pathParams) {
        return send(Method.GET, path, null, pathParams);
    }

    /** getWithQuery("/booking", Map.of("firstname", "Asha")) → GET /booking?firstname=Asha */
    public Response getWithQuery(String path, Map<String, ?> queryParams) {
        return request().queryParams(queryParams).request(Method.GET, path);
    }

    public Response post(String path, Object body) {
        return send(Method.POST, path, body);
    }

    public Response put(String path, Object body, Object... pathParams) {
        return send(Method.PUT, path, body, pathParams);
    }

    public Response patch(String path, Object body, Object... pathParams) {
        return send(Method.PATCH, path, body, pathParams);
    }

    public Response delete(String path, Object... pathParams) {
        return send(Method.DELETE, path, null, pathParams);
    }

    // ===================== Helpers =====================

    private Response send(Method method, String path, Object body, Object... pathParams) {
        RequestSpecification request = request();
        if (body != null) {
            request.body(body);                                         // object / record → JSON (Jackson)
        }
        return request.request(method, path, pathParams);
    }

    /** Fresh request with the shared settings copied in – nothing static, nothing shared is changed. */
    private RequestSpecification request() {
        return RestAssured.given().spec(baseSpec);                      // ★ KEY LOGIC – fresh request per call
    }

    private static RequestSpecification buildSpec(String token) {
        int timeoutMs = ConfigReader.getInt("api.timeout") * 1000;
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setBaseUri(ConfigReader.get("api.base.url"))
                .setContentType(ContentType.JSON)
                .setAccept("application/json")                            // Restful-Booker: 418 without Accept
                .setConfig(RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", timeoutMs)  // ⏱️ RestAssured default = wait forever
                        .setParam("http.socket.timeout", timeoutMs)))
                .addFilter(LOG_FILTER);
        if (token != null) {
            builder.addCookie(TOKEN_COOKIE, token);                     // 🔑 Cookie: token=<token>
        }
        return builder.build();
    }
}
