package com.automation.framework.base;

import com.automation.framework.api.BookingApi;
import com.automation.framework.api.models.Booking;
import com.automation.framework.api.models.BookingDates;
import com.automation.framework.api.models.BookingResponse;
import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.security.CryptoUtil;
import io.restassured.response.Response;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeMethod;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * File 23. BaseApiTest – parent of every API test class.
 *
 * Purpose  : one BookingApi per thread; every booking a test creates is tracked and deleted afterwards.
 * Rules    : setup fails loudly, cleanup never fails the run; no writes on a read-only env (UAT).
 *
 * Logic:
 *   1. bookingApi() → this thread's BookingApi (its token cache isn't thread-safe).
 *   2. createBooking() → POST, fail fast unless 200, add the id to a thread-safe queue.
 *   3. @AfterClass(alwaysRun) → DELETE every tracked id; a failed delete only logs.
 * Key line : createdBookingIds.add(id);  – tracked the moment it exists
 *
 * Trick to remember : "Create, track, clean – and cleanup never shouts."
 */
public abstract class BaseApiTest {

    protected final Logger log = LogManager.getLogger(getClass());

    private static final ThreadLocal<BookingApi> BOOKING_API = ThreadLocal.withInitial(BookingApi::new);

    private final Queue<Integer> createdBookingIds = new ConcurrentLinkedQueue<>();   // ids from parallel methods

    @BeforeMethod(alwaysRun = true)
    public final void logStart(Method method) {
        log.info("Start {} | env={} | api={}", method.getName(),
                ConfigReader.environment().key(), ConfigReader.get("api.base.url"));
    }

    /** This thread's BookingApi – parallel methods never share the token cache. */
    protected BookingApi bookingApi() {
        return BOOKING_API.get();
    }

    /** Unique booking: Datafaker names, check-in tomorrow, check-out in 3 days. */
    protected Booking newBooking() {
        return new Booking(TestDataFactory.firstName(), TestDataFactory.lastName(), 150, true,
                new BookingDates(TestDataFactory.futureDate(1), TestDataFactory.futureDate(3)), "Breakfast");
    }

    /** Setup step: creates a booking, fails fast unless 200, and tracks the id for cleanup. */
    protected int createBooking(Booking booking) {
        if (ConfigReader.environment().isReadOnly()) {
            throw new SkipException("createBooking writes data – not run on read-only env '"
                    + ConfigReader.environment().key() + "'");
        }
        Response response = bookingApi().create(booking);
        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("Test setup failed: POST /booking returned " + response.getStatusCode());
        }
        int id = response.as(BookingResponse.class).bookingId();
        createdBookingIds.add(id);                                   // ★ KEY LOGIC – tracked the moment it exists
        return id;
    }

    /** Call after the test deleted the booking itself, so cleanup doesn't try again. */
    protected void forgetBooking(int id) {
        createdBookingIds.remove(id);                                // Queue: removes by value, not index
    }

    protected List<Integer> trackedBookingIds() {
        return List.copyOf(createdBookingIds);
    }

    @AfterClass(alwaysRun = true)
    public final void deleteCreatedBookings() {
        if (createdBookingIds.isEmpty()) {
            return;
        }
        if (System.getenv(CryptoUtil.KEY_ENV_VARIABLE) == null) {   // DELETE needs a token → needs the key
            log.warn("{} not set – {} booking(s) left for Restful-Booker's reset",
                    CryptoUtil.KEY_ENV_VARIABLE, createdBookingIds.size());
            return;
        }
        int total = createdBookingIds.size();
        int deleted = 0;
        for (Integer id : createdBookingIds) {
            try {
                int status = bookingApi().delete(id).getStatusCode();
                if (status == 201) {
                    deleted++;
                } else {
                    log.warn("Cleanup: DELETE booking {} returned {}", id, status);
                }
            } catch (RuntimeException e) {
                log.warn("Cleanup: booking {} not deleted: {}", id, e.getMessage());   // 🛡️ never fail the run
            }
        }
        createdBookingIds.clear();
        log.info("Cleanup: deleted {} of {} booking(s)", deleted, total);
    }
}
