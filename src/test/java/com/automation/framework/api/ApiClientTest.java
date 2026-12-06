package com.automation.framework.api;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.security.CryptoUtil;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for ApiClient (groups "framework", "api"). Needs internet.
 * Restful-Booker is a public practice API; it resets its data every few minutes.
 * (Self-tests call endpoints directly; real tests go through BookingApi – File 20a.)
 */
public class ApiClientTest {

    private final ApiClient client = new ApiClient();

    @Test(groups = {"framework", "api"})
    public void verifyPing() {
        assertEquals(client.get("/ping").getStatusCode(), 201, "Restful-Booker health check returns 201");
    }

    @Test(groups = {"framework", "api"})
    public void verifyPostThenGetWithPathAndQueryParams() {
        String firstName = TestDataFactory.firstName();
        int id = createBooking(firstName);

        Response byId = client.get("/booking/{id}", id);                               // path param
        assertEquals(byId.getStatusCode(), 200, "GET /booking/" + id);
        assertEquals(byId.jsonPath().getString("firstname"), firstName, "First name round trip");

        List<Integer> ids = client.getWithQuery("/booking", Map.of("firstname", firstName))   // query param
                .jsonPath().getList("bookingid", Integer.class);
        assertTrue(ids.contains(id), "Search by first name should find booking " + id);
    }

    @Test(groups = {"framework", "api"})
    public void verifyDeleteNeedsAuthToken() {
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {
            throw new SkipException(CryptoUtil.KEY_ENV_VARIABLE + " is not set – can't decrypt api.password");
        }
        int id = createBooking(TestDataFactory.firstName());

        assertEquals(client.delete("/booking/{id}", id).getStatusCode(), 403, "DELETE without token");
        assertEquals(client.withAuthToken(createToken()).delete("/booking/{id}", id).getStatusCode(), 201,
                "DELETE with token");
        assertEquals(client.get("/booking/{id}", id).getStatusCode(), 404, "Booking gone");
    }

    @Test(groups = {"framework", "api"})
    public void verifyErrorStatusIsReturnedNotThrown() {
        assertEquals(client.get("/booking/{id}", 999_999_999).getStatusCode(), 404, "Unknown id → 404, no exception");
    }

    // ---- helpers ----

    private int createBooking(String firstName) {
        Booking booking = new Booking(firstName, TestDataFactory.lastName(), 150, true,
                new BookingDates(TestDataFactory.futureDate(1), TestDataFactory.futureDate(3)), "Breakfast");
        Response created = client.post("/booking", booking);
        assertEquals(created.getStatusCode(), 200, "POST /booking");
        return created.jsonPath().getInt("bookingid");
    }

    private String createToken() {
        Response auth = client.post("/auth", Map.of(
                "username", ConfigReader.get("api.username"),
                "password", ConfigReader.getSecret("api.password")));        // 🔓 never logged
        String token = auth.jsonPath().getString("token");
        assertNotNull(token, "No token – check api.username / api.password (Restful-Booker answers 200 + 'Bad credentials')");
        return token;
    }

    // ---- test-only request models (real ones come with BookingApi in File 20a) ----
    record BookingDates(String checkin, String checkout) { }

    record Booking(String firstname, String lastname, int totalprice, boolean depositpaid,
                   BookingDates bookingdates, String additionalneeds) { }
}
