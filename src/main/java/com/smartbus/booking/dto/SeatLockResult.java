package com.smartbus.booking.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Response payload returned when a seat lock is acquired or extended.
 */
public record SeatLockResult(
    Long scheduleId,
    LocalDate journeyDate,
    Long seatId,
    String status,
    Instant lockedUntil
) {
}
