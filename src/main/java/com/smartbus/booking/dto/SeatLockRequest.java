package com.smartbus.booking.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Request body for locking or releasing a seat.
 */
public record SeatLockRequest(
    @NotNull(message = "scheduleId is required")
    Long scheduleId,

    @NotNull(message = "journeyDate is required")
    LocalDate journeyDate,

    @NotNull(message = "userId is required")
    Long userId
) {
}
