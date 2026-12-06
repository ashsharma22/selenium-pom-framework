package com.automation.framework.base;

import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

/** Framework self-test for BaseApiTest (groups "framework", "api"). Needs internet. */
public class BaseApiTestSelfTest extends BaseApiTest {

    @Test(groups = {"framework", "api"})
    public void verifyCreatedBookingIsTracked() {
        int id = createBooking(newBooking());

        assertEquals(bookingApi().getById(id).getStatusCode(), 200, "Booking exists");
        assertTrue(trackedBookingIds().contains(id), "Id tracked for @AfterClass cleanup");
    }

    @Test(groups = {"framework", "api"})
    public void verifySameApiObjectOnSameThread() {
        assertSame(bookingApi(), bookingApi(), "One BookingApi per thread");
    }
}
