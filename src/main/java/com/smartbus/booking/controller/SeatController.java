package com.smartbus.booking.controller;

import com.smartbus.booking.dto.SeatAvailabilityResponse;
import com.smartbus.booking.dto.SeatAvailabilityResponse.LockedSeatInfo;
import com.smartbus.booking.dto.SeatLockRequest;
import com.smartbus.booking.dto.SeatLockResult;
import com.smartbus.booking.entity.BookingPassenger;
import com.smartbus.booking.repository.BookingPassengerRepository;
import com.smartbus.booking.service.SeatLockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * REST endpoints for locking/releasing seats and inspecting live seat occupancy.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SeatController {

    private static final int ACTIVE_BOOKING_FLAG = 1;

    private final SeatLockService seatLockService;
    private final BookingPassengerRepository bookingPassengerRepository;

    @PostMapping("/seats/{seatId}/lock")
    public ResponseEntity<SeatLockResult> lockSeat(
        @PathVariable Long seatId,
        @Valid @RequestBody SeatLockRequest request
    ) {
        SeatLockResult result = seatLockService.lockSeat(
            request.scheduleId(),
            request.journeyDate(),
            seatId,
            request.userId()
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/seats/{seatId}/release")
    public ResponseEntity<Map<String, Object>> releaseSeat(
        @PathVariable Long seatId,
        @Valid @RequestBody SeatLockRequest request
    ) {
        seatLockService.releaseSeat(
            request.scheduleId(),
            request.journeyDate(),
            seatId,
            request.userId()
        );
        return ResponseEntity.ok(Map.of(
            "seatId", seatId,
            "status", "RELEASED"
        ));
    }

    @GetMapping("/schedules/{scheduleId}/seats")
    public ResponseEntity<SeatAvailabilityResponse> getSeatAvailability(
        @PathVariable Long scheduleId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate journeyDate,
        @RequestParam(required = false) Long userId
    ) {
        List<Long> bookedSeatIds = bookingPassengerRepository
            .findByScheduleIdAndJourneyDateAndActiveFlag(scheduleId, journeyDate, ACTIVE_BOOKING_FLAG)
            .stream()
            .map(BookingPassenger::getSeatId)
            .toList();

        Map<Long, Long> lockedOwners = seatLockService.getLockedSeatOwners(scheduleId, journeyDate);
        List<LockedSeatInfo> lockedSeats = lockedOwners.entrySet().stream()
            .map(entry -> {
                String status = (userId != null && userId.equals(entry.getValue())) ? "SELECTED" : "LOCKED";
                return new LockedSeatInfo(entry.getKey(), status, entry.getValue());
            })
            .toList();

        return ResponseEntity.ok(new SeatAvailabilityResponse(
            scheduleId,
            journeyDate,
            bookedSeatIds,
            lockedSeats
        ));
    }
}
