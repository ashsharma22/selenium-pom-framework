package com.automation.framework.data.models;

import com.automation.framework.data.DataRow;

import java.util.List;

/** File 25. CheckoutData – one row of ui/checkout-positive.json or ui/checkout-negative.json. */
public record CheckoutData(String id, String description, List<String> products, Customer customer,
                           String expectedMessage) implements DataRow {

    public record Customer(String firstName, String lastName, String postalCode) {
    }

    @Override
    public String toString() {
        return id + " – " + description;
    }
}
