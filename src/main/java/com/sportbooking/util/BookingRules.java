package com.sportbooking.util;

/**
 * Business rules of the booking process, kept in one place so they are easy to change.
 *
 * Booking status flow:
 *
 *   (slot available)
 *        | user books
 *        v
 *   Pending  -- paid within the payment window -->  Confirmed  -- session ends -->  Completed
 *      |                                               |
 *      | not paid in time / user cancels               | user cancels (until 24 h before start)
 *      v                                               v
 *   Cancelled                                       Cancelled
 *
 * Pending and Confirmed bookings both block the slot for other users.
 * Cancelled bookings free the slot again but stay in the user's history.
 */
public final class BookingRules {

    private BookingRules() {}

    public static final String PENDING = "Pending";
    public static final String CONFIRMED = "Confirmed";
    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";

    /** A Pending booking must be paid within this many hours of being made (or before it starts, if sooner). */
    public static final int PAYMENT_WINDOW_HOURS = 24;

    /** A Confirmed booking can be cancelled until this many hours before it starts. */
    public static final int CANCEL_DEADLINE_HOURS = 24;

    /** How many days ahead a user may book. */
    public static final int MAX_DAYS_AHEAD = 30;

    /** Upper limit per equipment item in one booking. */
    public static final int MAX_EQUIPMENT_QTY = 10;

    /** Text shown to users for each status. */
    public static String label(String status) {
        if (PENDING.equals(status)) return "Awaiting payment";
        return status;
    }
}
