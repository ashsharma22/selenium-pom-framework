package com.automation.framework.listeners;

import com.automation.framework.data.DataRow;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Framework self-test for TestListener helpers (group "framework"). Offline, no browser. */
public class TestListenerTest {

    private record Row(String id, String description) implements DataRow {
    }

    @Test(groups = "framework")
    public void verifyPlainTestId() {
        assertEquals(TestListener.testId("LoginTest", "verifyLockedOut", new Object[0]),
                "LoginTest.verifyLockedOut", "No parameters");
    }

    @Test(groups = "framework")
    public void verifyDataRowIdAdded() {
        Object[] parameters = {new Row("TC_CHK_02", "Empty first name")};
        assertEquals(TestListener.testId("CheckoutTest", "verifyCheckout", parameters),
                "CheckoutTest.verifyCheckout[TC_CHK_02]", "Row id in the test id");
    }

    @Test(groups = "framework")
    public void verifyOtherParametersIgnored() {
        assertEquals(TestListener.testId("ProductsTest", "verifySort", new Object[]{"lohi"}),
                "ProductsTest.verifySort", "A plain String is not a DataRow");
    }

    @Test(groups = "framework")
    public void verifyStackTraceText() {
        String text = TestListener.stackTrace(new IllegalStateException("boom"));
        assertTrue(text.startsWith("java.lang.IllegalStateException: boom"), "First line: " + text.lines().findFirst());
        assertEquals(TestListener.stackTrace(null), "", "No error → empty");
    }
}
