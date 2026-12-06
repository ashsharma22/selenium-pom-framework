package com.automation.framework.data;

import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Framework self-test for TestDataFactory (group "framework"). No browser. */
public class TestDataFactoryTest {

    private static final int SAMPLES = 50;
    private static final int THREADS = 4;
    private static final int IDS_PER_THREAD = 250;

    @Test(groups = "framework")
    public void verifyNamesAreLettersOnly() {
        for (int i = 0; i < SAMPLES; i++) {
            String first = TestDataFactory.firstName();
            String last = TestDataFactory.lastName();
            assertTrue(first.matches("[A-Za-z]+"), "First name should be letters only: " + first);
            assertTrue(last.matches("[A-Za-z]+"), "Last name should be letters only: " + last);
        }
    }

    @Test(groups = "framework")
    public void verifyPostcodeIsSixDigitPin() {
        for (int i = 0; i < SAMPLES; i++) {
            String pin = TestDataFactory.postcode();
            assertTrue(pin.matches("[1-9]\\d{5}"), "Expected a 6-digit PIN without a leading 0: " + pin);
        }
    }

    @Test(groups = "framework")
    public void verifyEmailHasMarkerAndTestDomain() {
        String email = TestDataFactory.email();
        assertTrue(email.startsWith(TestDataFactory.MARKER.toLowerCase()), "Email should start with auto_: " + email);
        assertTrue(email.endsWith("@" + TestDataFactory.EMAIL_DOMAIN), "Email should use the test domain: " + email);
        assertTrue(email.length() <= 100, "Must fit customers.email VARCHAR(100)");
    }

    @Test(groups = "framework")
    public void verifyUniqueIdsAcrossThreads() throws Exception {
        Callable<List<String>> task = () -> IntStream.range(0, IDS_PER_THREAD)
                .mapToObj(i -> TestDataFactory.uniqueId())
                .toList();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            Set<String> ids = new HashSet<>();
            for (Future<List<String>> result : pool.invokeAll(Collections.nCopies(THREADS, task))) {
                ids.addAll(result.get());
            }
            assertEquals(ids.size(), THREADS * IDS_PER_THREAD, "Every id must be unique");
            assertTrue(ids.stream().allMatch(id -> id.startsWith(TestDataFactory.MARKER)), "Every id carries AUTO_");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test(groups = "framework")
    public void verifyFutureDate() {
        assertEquals(TestDataFactory.futureDate(3), LocalDate.now().plusDays(3).toString(), "Today + 3");
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = "futureDate needs days >= 1.*")
    public void verifyFutureDateRejectsToday() {
        TestDataFactory.futureDate(0);
    }
}