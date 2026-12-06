package com.automation.framework.ui;

import com.automation.framework.base.BaseTest;
import com.automation.framework.data.JsonDataReader;
import com.automation.framework.data.models.CheckoutData;
import com.automation.framework.pages.CheckoutPage;
import com.automation.framework.pages.ProductsPage;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/** File 25. Checkout end to end: positive rows complete the order, negative rows show the field error. */
public class CheckoutTest extends BaseTest {

    @DataProvider(name = "checkoutPositive", parallel = true)
    public Object[][] checkoutPositive() {
        return JsonDataReader.toDataProvider("ui/checkout-positive.json", CheckoutData.class);
    }

    @DataProvider(name = "checkoutNegative", parallel = true)
    public Object[][] checkoutNegative() {
        return JsonDataReader.toDataProvider("ui/checkout-negative.json", CheckoutData.class);
    }

    @Test(dataProvider = "checkoutPositive", groups = {"smoke", "regression"})
    public void verifyCheckoutCompletes(CheckoutData data) {
        CheckoutPage checkout = startCheckout(data).continueToOverview();

        assertEquals(checkout.finish().completeHeader(), data.expectedMessage(), data.toString());
    }

    @Test(dataProvider = "checkoutNegative", groups = "regression")
    public void verifyCheckoutShowsError(CheckoutData data) {
        CheckoutPage checkout = startCheckout(data).continueExpectingError();

        assertEquals(checkout.errorMessage(), data.expectedMessage(), data.toString());
    }

    /** Arrange: log in, add the row's products, open checkout, type the row's customer. */
    private CheckoutPage startCheckout(CheckoutData data) {
        ProductsPage products = loginAsDefaultUser();
        data.products().forEach(products::addToCart);
        CheckoutData.Customer customer = data.customer();
        return products.openCart().checkout()
                .fillDetails(customer.firstName(), customer.lastName(), customer.postalCode());
    }
}
