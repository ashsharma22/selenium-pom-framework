package com.automation.framework.ui;

import com.automation.framework.base.BaseTest;
import com.automation.framework.pages.ProductsPage.SortOption;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import static org.testng.Assert.assertEquals;

/** File 25. Products: sorting by price and by name. */
public class ProductsTest extends BaseTest {

    @Test(groups = "regression", description = "Sort by price low → high")
    public void verifySortPriceLowToHigh() {
        List<BigDecimal> prices = loginAsDefaultUser().sortBy(SortOption.PRICE_LOW_TO_HIGH).prices();

        assertEquals(prices, prices.stream().sorted().toList(), "Prices in ascending order");
    }

    @Test(groups = "regression", description = "Sort by name Z → A")
    public void verifySortNameZToA() {
        List<String> names = loginAsDefaultUser().sortBy(SortOption.NAME_Z_TO_A).productNames();

        assertEquals(names, names.stream().sorted(Comparator.reverseOrder()).toList(), "Names in Z → A order");
    }
}
