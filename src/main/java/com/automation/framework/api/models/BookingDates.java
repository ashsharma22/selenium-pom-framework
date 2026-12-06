package com.automation.framework.api.models;

/** Check-in / check-out dates as "yyyy-MM-dd" text, e.g. "2026-12-07". */
public record BookingDates(String checkin, String checkout) {
}
