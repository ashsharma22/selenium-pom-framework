package com.automation.framework.api.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * File 20a. Booking – request and response body of Restful-Booker /booking.
 * Java names in code (firstName), API names in JSON (firstname) via @JsonProperty.
 * Record → immutable, equals() compares every field (nested BookingDates too).
 */
public record Booking(
        @JsonProperty("firstname") String firstName,
        @JsonProperty("lastname") String lastName,
        @JsonProperty("totalprice") int totalPrice,
        @JsonProperty("depositpaid") boolean depositPaid,
        @JsonProperty("bookingdates") BookingDates bookingDates,
        @JsonProperty("additionalneeds") String additionalNeeds) {
}
