package com.smartbus.booking.repository;

import com.smartbus.booking.entity.BookingPassenger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BookingPassengerRepository extends JpaRepository<BookingPassenger, Long> {

    List<BookingPassenger> findByScheduleIdAndJourneyDateAndActiveFlag(
        Long scheduleId,
        LocalDate journeyDate,
        Integer activeFlag
    );

    boolean existsByScheduleIdAndJourneyDateAndSeatIdAndActiveFlag(
        Long scheduleId,
        LocalDate journeyDate,
        Long seatId,
        Integer activeFlag
    );
}
