package com.automation.framework.api;

import com.automation.framework.api.models.AuthRequest;
import com.automation.framework.api.models.Booking;
import com.automation.framework.config.ConfigReader;
import io.restassured.response.Response;

import java.util.Map;

/**
 * File 20a. BookingApi – Restful-Booker's booking endpoints (the API twin of a page object).
 *
 * Purpose  : tests call business methods (create, update, delete); endpoints and auth rules live here only.
 * Rules    : no assertions – return the Response, the test decides; one instance per test method.
 * Used by  : BookingApiTest (File 20a), API tests (File 25)
 *
 * Logic:
 *   1. Endpoints are constants; {id} is filled from the method argument.
 *   2. Reads (create, get, search) use the plain client; writes (PUT, PATCH, DELETE) need a token.
 *   3. authorised() gets the token on the first write and reuses that client afterwards.
 *   4. createToken() sends AuthRequest (password from getSecret) and fails fast if no token comes back.
 * Key line : if (authorised == null) authorised = client.withAuthToken(createToken());
 *
 * Trick to remember : "Pages for screens, services for endpoints – token once, reuse it."
 */
public final class BookingApi {

    private static final String AUTH = "/auth";
    private static final String BOOKING = "/booking";
    private static final String BOOKING_BY_ID = "/booking/{id}";

    private final ApiClient client;
    private ApiClient authorised;                                       // created on the first write call

    public BookingApi() {
        this(new ApiClient());
    }

    public BookingApi(ApiClient client) {
        this.client = client;
    }

    // ===================== No token needed =====================

    public Response create(Booking booking) {
        return client.post(BOOKING, booking);
    }

    public Response getById(int id) {
        return client.get(BOOKING_BY_ID, id);
    }

    public Response searchByName(String firstName, String lastName) {
        return client.getWithQuery(BOOKING, Map.of("firstname", firstName, "lastname", lastName));
    }

    // ===================== Token needed =====================

    /** PUT – replaces the whole booking. */
    public Response update(int id, Booking booking) {
        return authorised().put(BOOKING_BY_ID, booking, id);
    }

    /** PATCH – changes only the given fields; keys are API names, e.g. "firstname". */
    public Response partialUpdate(int id, Map<String, ?> fields) {
        return authorised().patch(BOOKING_BY_ID, fields, id);
    }

    public Response delete(int id) {
        return authorised().delete(BOOKING_BY_ID, id);
    }

    /** POST /auth → token. Restful-Booker answers 200 even for bad credentials, so check the token itself. */
    public String createToken() {
        AuthRequest credentials = new AuthRequest(
                ConfigReader.get("api.username"), ConfigReader.getSecret("api.password"));   // 🔓 memory only
        Response response = client.post(AUTH, credentials);
        String token = response.jsonPath().getString("token");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("No auth token (status " + response.getStatusCode() + ", reason '"
                    + response.jsonPath().getString("reason") + "'). Check api.username / api.password.");
        }
        return token;
    }

    private ApiClient authorised() {
        if (authorised == null) {
            authorised = client.withAuthToken(createToken());           // ★ KEY LOGIC – token once, then reused
        }
        return authorised;
    }
}
