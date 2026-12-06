package com.automation.framework.data;

/**
 * File 24. DataRow – what every data-driven row has: an id and a description.
 *
 * A record like  record CheckoutData(String id, String description, ...) implements DataRow
 * gets both methods for free – its accessors id() and description() are the interface methods.
 * The listener adds the id to the test id: CheckoutTest.verifyCheckout[TC_CHK_02].
 */
public interface DataRow {

    String id();

    String description();
}
