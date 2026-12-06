package com.automation.framework.ui;

import com.automation.framework.base.BaseTest;
import com.automation.framework.data.JsonDataReader;
import com.automation.framework.data.models.LoginData;
import com.automation.framework.pages.LoginPage;
import com.automation.framework.pages.ProductsPage;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/** File 25. Login: valid user lands on Products; invalid / locked-out users see the right error. */
public class LoginTest extends BaseTest {

    @Test(groups = {"smoke", "regression"}, description = "Valid login lands on the Products page")
    public void verifyValidLoginLandsOnProducts() {
        ProductsPage products = loginAsDefaultUser();

        assertEquals(products.title(), "Products", "Page title after login");
    }

    @DataProvider(name = "invalidLogins", parallel = true)
    public Object[][] invalidLogins() {
        return JsonDataReader.toDataProvider("ui/login-negative.json", LoginData.class);
    }

    @Test(dataProvider = "invalidLogins", groups = "regression")
    public void verifyInvalidLoginShowsError(LoginData data) {
        LoginPage login = openApp().loginExpectingError(data.username(), data.resolvedPassword());

        assertEquals(login.errorMessage(), data.expectedError(), data.toString());
    }
}
