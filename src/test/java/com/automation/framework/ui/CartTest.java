package com.automation.framework.ui;

import com.automation.framework.base.BaseTest;
import com.automation.framework.pages.CartPage;
import com.automation.framework.pages.ProductsPage;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/** File 25. Cart: badge count after add; remove empties the cart. */
public class CartTest extends BaseTest {

    private static final String BACKPACK = "Sauce Labs Backpack";   // fixed catalogue item (reference data)

    @Test(groups = {"smoke", "regression"}, description = "Add one product → cart badge shows 1")
    public void verifyAddProductShowsBadge() {
        ProductsPage products = loginAsDefaultUser().addToCart(BACKPACK);

        assertEquals(products.cartCount(), 1, "Cart badge after adding one product");
    }

    @Test(groups = "regression", description = "Remove the only product → cart is empty")
    public void verifyRemoveFromCartEmptiesCart() {
        CartPage cart = loginAsDefaultUser().addToCart(BACKPACK).openCart().remove(BACKPACK);

        assertEquals(cart.itemCount(), 0, "Cart after removing the only product");
    }
}
