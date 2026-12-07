package com.sportbooking.dao;

/**
 * A booking was refused for a reason the user should see
 * (slot already taken, facility closed, invalid choice...).
 * The message is shown on the page as it is.
 */
public class BookingException extends Exception {
    private static final long serialVersionUID = 1L;

    public BookingException(String message) {
        super(message);
    }
}
