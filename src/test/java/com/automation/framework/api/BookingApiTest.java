package com.automation.framework.api;

import com.automation.framework.api.models.AuthRequest;
import com.automation.framework.api.models.Booking;
import com.automation.framework.api.models.BookingDates;
import com.automation.framework.api.models.BookingResponse;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.security.CryptoUtil;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for BookingApi and the models (groups "framework", "api"). Needs internet.
 * Every created booking id is tracked and deleted in @AfterClass (teardown cleanup).
 */
public class BookingApiTest {

    private final List<Integer> createdIds = Collections.synchronizedList(new ArrayList<>());

    @AfterClass(alwaysRun = true)
    public void deleteCreatedBookings() {
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null || createdIds.isEmpty()) {
            return;                                                     // Restful-Booker also resets itself
        }
        BookingApi bookingApi = new BookingApi();
        createdIds.forEach(bookingApi::delete);                         // 🧹 status not checked in cleanup
    }

    @Test(groups = {"framework", "api"})
    public void verifyCreateAndGetRoundTrip() {
        BookingApi bookingApi = new BookingApi();
        Booking booking = newBooking();

        Response created = bookingApi.create(booking);
        assertEquals(created.getStatusCode(), 200, "POST /booking");
        BookingResponse body = created.as(BookingResponse.class);
        createdIds.add(body.bookingId());

        assertTrue(body.bookingId() > 0, "New booking id");
        assertEquals(body.booking(), booking, "Response echoes what was sent");
        assertEquals(bookingApi.getById(body.bookingId()).as(Booking.class), booking, "GET returns the same booking");
    }

    @Test(groups = {"framework", "api"})
    public void verifySearchByName() {
        BookingApi bookingApi = new BookingApi();
        Booking booking = newBooking();
        int id = createAndTrack(bookingApi, booking);

        List<Integer> ids = bookingApi.searchByName(booking.firstName(), booking.lastName())
                .jsonPath().getList("bookingid", Integer.class);
        assertTrue(ids.contains(id), "Search by name should find booking " + id);
    }

    @Test(groups = {"framework", "api"})
    public void verifyUpdateAndPartialUpdate() {
        requireSecretKey();
        BookingApi bookingApi = new BookingApi();
        int id = createAndTrack(bookingApi, newBooking());

        Booking changed = newBooking();
        Response put = bookingApi.update(id, changed);
        assertEquals(put.getStatusCode(), 200, "PUT /booking/" + id);
        assertEquals(put.as(Booking.class), changed, "PUT replaces the whole booking");

        Response patch = bookingApi.partialUpdate(id, Map.of("firstname", "Patched"));
        assertEquals(patch.getStatusCode(), 200, "PATCH /booking/" + id);
        Booking patched = patch.as(Booking.class);
        assertEquals(patched.firstName(), "Patched", "PATCH changes the given field");
        assertEquals(patched.lastName(), changed.lastName(), "PATCH leaves other fields alone");
    }

    @Test(groups = {"framework", "api"})
    public void verifyDeleteThenNotFound() {
        requireSecretKey();
        BookingApi bookingApi = new BookingApi();
        int id = createAndTrack(bookingApi, newBooking());

        assertEquals(bookingApi.delete(id).getStatusCode(), 201, "DELETE /booking/" + id);
        createdIds.remove(Integer.valueOf(id));                         // ⚠️ remove(id) would remove by INDEX
        assertEquals(bookingApi.getById(id).getStatusCode(), 404, "Deleted booking is gone");
    }

    @Test(groups = {"framework", "api"})
    public void verifyAuthRequestHidesPassword() {
        String text = new AuthRequest("admin", "secret123").toString();
        assertFalse(text.contains("secret123"), "toString must not show the password: " + text);
    }

    // ---- helpers ----

    private Booking newBooking() {
        return new Booking(TestDataFactory.firstName(), TestDataFactory.lastName(), 150, true,
                new BookingDates(TestDataFactory.futureDate(1), TestDataFactory.futureDate(3)), "Breakfast");
    }

    private int createAndTrack(BookingApi bookingApi, Booking booking) {
        Response created = bookingApi.create(booking);
        assertEquals(created.getStatusCode(), 200, "POST /booking");
        int id = created.as(BookingResponse.class).bookingId();
        createdIds.add(id);
        return id;
    }

    private void requireSecretKey() {
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {
            throw new SkipException(CryptoUtil.KEY_ENV_VARIABLE + " is not set – can't decrypt api.password");
        }
    }
}
