package com.smartbus.booking.dto;

import com.smartbus.booking.entity.Booking;
import com.smartbus.booking.entity.BookingPassenger;
import com.smartbus.booking.entity.BookingStatus;
import com.smartbus.booking.entity.Gender;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * API response DTO for a booking and its passengers.
 * Prevents exposing JPA entities directly or triggering bidirectional JSON loops.
 */
public record BookingResponse(
    Long id,
    String bookingRef,
    Long userId,
    Long scheduleId,
    LocalDate journeyDate,
    String boardingPoint,
    String droppingPoint,
    BigDecimal baseFare,
    BigDecimal taxAmount,
    BigDecimal convenienceFee,
    BigDecimal totalAmount,
    BookingStatus status,
    LocalDateTime createdAt,
    List<PassengerResponse> passengers
) {
    public record PassengerResponse(
        Long id,
        Long seatId,
        String seatNumber,
        String passengerName,
        Integer age,
        Gender gender,
        BigDecimal seatFare
    ) {
        public static PassengerResponse from(BookingPassenger passenger) {
            return new PassengerResponse(
                passenger.getId(),
                passenger.getSeatId(),
                passenger.getSeatNumber(),
                passenger.getPassengerName(),
                passenger.getAge(),
                passenger.getGender(),
                passenger.getSeatFare()
            );
        }
    }

    public static BookingResponse from(Booking booking) {
        List<PassengerResponse> passengerDtos = booking.getPassengers()
            .stream()
            .map(PassengerResponse::from)
            .toList();

        return new BookingResponse(
            booking.getId(),
            booking.getBookingRef(),
            booking.getUserId(),
            booking.getScheduleId(),
            booking.getJourneyDate(),
            booking.getBoardingPoint(),
            booking.getDroppingPoint(),
            booking.getBaseFare(),
            booking.getTaxAmount(),
            booking.getConvenienceFee(),
            booking.getTotalAmount(),
            booking.getStatus(),
            booking.getCreatedAt(),
            passengerDtos
        );
    }
}
