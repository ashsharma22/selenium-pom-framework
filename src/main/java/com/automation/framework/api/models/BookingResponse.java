package com.automation.framework.api.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/** POST /booking response: {"bookingid": 12, "booking": {...}} */
public record BookingResponse(@JsonProperty("bookingid") int bookingId, Booking booking) {
}
