package com.smartbus.booking.exception;

/**
 * Thrown when a requested seat is already booked or locked by another user.
 * Maps to HTTP 409 Conflict.
 */
public class SeatUnavailableException extends RuntimeException {
    public SeatUnavailableException(String message) {
        super(message);
    }
}
