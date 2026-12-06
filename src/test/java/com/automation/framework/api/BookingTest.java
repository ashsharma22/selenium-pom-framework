package com.automation.framework.api;

import com.automation.framework.api.models.Booking;
import com.automation.framework.base.BaseApiTest;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.testng.Assert.assertEquals;

/**
 * File 25a. Booking API business tests (Restful-Booker): status, body and schema.
 * Setup and cleanup come from BaseApiTest; tests that create data are in group writes-data (removed on UAT).
 */
public class BookingTest extends BaseApiTest {

    private static final String BOOKING_SCHEMA = "schemas/booking-schema.json";
    private static final String BOOKING_BY_ID = "/booking/{id}";
    private static final int UNKNOWN_ID = 999_999_999;

    @Test(groups = {"smoke", "regression", "writes-data"}, description = "GET booking by id → 200 and matches the schema")
    public void verifyGetBookingMatchesSchema() {
        int id = createBooking(newBooking());

        bookingApi().getById(id).then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath(BOOKING_SCHEMA));         // ★ KEY LOGIC – contract check
    }

    @Test(groups = {"smoke", "regression", "writes-data"}, description = "Created booking is stored exactly as sent")
    public void verifyCreatedBookingIsStored() {
        Booking booking = newBooking();
        int id = createBooking(booking);

        Response response = bookingApi().getById(id);

        assertEquals(response.getStatusCode(), 200, "GET /booking/" + id);
        assertEquals(response.as(Booking.class), booking, "GET returns what was created");
    }

    @Test(groups = "regression", description = "Unknown booking id → 404")
    public void verifyUnknownBookingReturns404() {
        assertEquals(bookingApi().getById(UNKNOWN_ID).getStatusCode(), 404, "GET /booking/" + UNKNOWN_ID);
    }

    @Test(groups = {"regression", "writes-data"}, description = "PUT without a token is refused (403)")
    public void verifyUpdateWithoutTokenIsForbidden() {
        int id = createBooking(newBooking());

        Response response = new ApiClient().put(BOOKING_BY_ID, newBooking(), id);   // 🔒 no token on purpose

        assertEquals(response.getStatusCode(), 403, "PUT /booking/" + id + " without token");
    }

    @Test(groups = {"regression", "writes-data"}, description = "DELETE → 201, then GET → 404")
    public void verifyDeleteRemovesBooking() {
        int id = createBooking(newBooking());

        assertEquals(bookingApi().delete(id).getStatusCode(), 201, "DELETE /booking/" + id);
        forgetBooking(id);                                                   // already gone – skip in cleanup

        assertEquals(bookingApi().getById(id).getStatusCode(), 404, "GET after DELETE");
    }
}
