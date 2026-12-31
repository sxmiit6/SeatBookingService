package com.smartbus.booking.dto;

import com.smartbus.booking.entity.Gender;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request payload for creating a confirmed booking.
 * bookingRef acts as the idempotency key.
 */
public record CreateBookingRequest(
    @NotBlank(message = "bookingRef is required")
    String bookingRef,

    @NotNull(message = "userId is required")
    Long userId,

    @NotNull(message = "scheduleId is required")
    Long scheduleId,

    @NotNull(message = "journeyDate is required")
    LocalDate journeyDate,

    @NotBlank(message = "boardingPoint is required")
    String boardingPoint,

    @NotBlank(message = "droppingPoint is required")
    String droppingPoint,

    @NotNull(message = "baseFare is required")
    @DecimalMin(value = "0.0", message = "baseFare must be non-negative")
    BigDecimal baseFare,

    @NotNull(message = "taxAmount is required")
    @DecimalMin(value = "0.0", message = "taxAmount must be non-negative")
    BigDecimal taxAmount,

    @NotNull(message = "convenienceFee is required")
    @DecimalMin(value = "0.0", message = "convenienceFee must be non-negative")
    BigDecimal convenienceFee,

    @NotNull(message = "totalAmount is required")
    @DecimalMin(value = "0.0", message = "totalAmount must be non-negative")
    BigDecimal totalAmount,

    @NotEmpty(message = "At least one passenger is required")
    @Valid
    List<PassengerRequest> passengers
) {
    public record PassengerRequest(
        @NotNull(message = "seatId is required")
        Long seatId,

        @NotBlank(message = "seatNumber is required")
        String seatNumber,

        @NotBlank(message = "passengerName is required")
        String passengerName,

        @NotNull(message = "age is required")
        @Min(value = 1, message = "age must be at least 1")
        @Max(value = 120, message = "age must be at most 120")
        Integer age,

        @NotNull(message = "gender is required")
        Gender gender,

        @NotNull(message = "seatFare is required")
        @DecimalMin(value = "0.0", message = "seatFare must be non-negative")
        BigDecimal seatFare
    ) {
    }
}
