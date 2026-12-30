package com.smartbus.booking.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Live seat occupancy snapshot combining permanent MySQL bookings and temporary Redis locks.
 */
public record SeatAvailabilityResponse(
    Long scheduleId,
    LocalDate journeyDate,
    List<Long> bookedSeatIds,
    List<LockedSeatInfo> lockedSeats
) {
    public record LockedSeatInfo(
        Long seatId,
        String status,
        Long lockedByUserId
    ) {
    }
}
