package com.smartbus.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a single passenger and seat inside a Booking.
 *
 * Double-booking prevention:
 * activeFlag is 1 while active and set to NULL on cancellation.
 * MySQL allows multiple NULLs in a UNIQUE index, so cancelling frees the seat
 * for resale while preserving the historical booking record.
 */
@Entity
@Table(
    name = "booking_passengers",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_active_seat_booking",
            columnNames = {"schedule_id", "journey_date", "seat_id", "active_flag"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class BookingPassenger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "schedule_id", nullable = false)
    private Long scheduleId;

    @Column(name = "journey_date", nullable = false)
    private LocalDate journeyDate;

    @Column(name = "seat_id", nullable = false)
    private Long seatId;

    /**
     * Deliberate historical snapshot so e-tickets always show the sold seat number
     * even if the bus layout is modified later.
     */
    @Column(name = "seat_number", nullable = false, length = 16)
    private String seatNumber;

    @Column(name = "passenger_name", nullable = false, length = 100)
    private String passengerName;

    @Column(name = "age", nullable = false)
    private Integer age;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Column(name = "seat_fare", nullable = false, precision = 10, scale = 2)
    private BigDecimal seatFare;

    /**
     * 1 = active booking, NULL = cancelled (releases unique seat constraint).
     */
    @Column(name = "active_flag")
    private Integer activeFlag = 1;
}
