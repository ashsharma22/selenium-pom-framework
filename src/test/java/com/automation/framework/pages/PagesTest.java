package com.automation.framework.pages;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.data.TestDataFactory;
import com.automation.framework.driver.BrowserType;
import com.automation.framework.driver.DriverManager;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for the page objects (groups "framework", "browser").
 * Proves locators, page-ready waits and navigation. Real UI tests with BaseTest come in File 25.
 */
public class PagesTest {

    private static final String BACKPACK = "Sauce Labs Backpack";
    private static final String BIKE_LIGHT = "Sauce Labs Bike Light";

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        DriverManager.initDriver(BrowserType.current(), true);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverManager.quitDriver();
    }

    @Test(groups = {"framework", "browser"})
    public void verifyLoginLandsOnProducts() {
        ProductsPage products = new LoginPage().open().loginAsDefaultUser();

        assertEquals(products.title(), "Products", "Title after login");
        assertEquals(products.productNames().size(), 6, "Products shown");
        assertEquals(products.cartCount(), 0, "Empty cart has no badge");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyLockedOutUserSeesError() {
        LoginPage login = new LoginPage().open()
                .loginExpectingError("locked_out_user", ConfigReader.getSecret("ui.password"));

        assertTrue(login.errorMessage().contains("locked out"), "Error text was: " + login.errorMessage());
    }

    @Test(groups = {"framework", "browser"})
    public void verifySortPriceLowToHigh() {
        List<BigDecimal> prices = new LoginPage().open().loginAsDefaultUser()
                .sortBy(ProductsPage.SortOption.PRICE_LOW_TO_HIGH)
                .prices();

        assertEquals(prices, prices.stream().sorted().toList(), "Prices low → high");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyEndToEndCheckout() {
        ProductsPage products = new LoginPage().open().loginAsDefaultUser()
                .addToCart(BACKPACK)
                .addToCart(BIKE_LIGHT);
        assertEquals(products.cartCount(), 2, "Badge after adding 2");

        CartPage cart = products.openCart();
        assertEquals(Set.copyOf(cart.itemNames()), Set.of(BACKPACK, BIKE_LIGHT), "Cart items");

        CheckoutPage checkout = cart.checkout()
                .fillDetails(TestDataFactory.firstName(), TestDataFactory.lastName(), TestDataFactory.postcode())
                .continueToOverview();
        assertEquals(checkout.itemTotal().compareTo(new BigDecimal("39.98")), 0, "Item total = 29.99 + 9.99");
        assertEquals(checkout.total().compareTo(checkout.itemTotal().add(checkout.tax())), 0, "Total = item total + tax");

        assertEquals(checkout.finish().completeHeader(), "Thank you for your order!", "Order complete");
    }
}
