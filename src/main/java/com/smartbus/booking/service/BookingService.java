package com.smartbus.booking.service;

import com.smartbus.booking.dto.BookingResponse;
import com.smartbus.booking.dto.CreateBookingRequest;
import com.smartbus.booking.dto.CreateBookingRequest.PassengerRequest;
import com.smartbus.booking.entity.Booking;
import com.smartbus.booking.entity.BookingPassenger;
import com.smartbus.booking.entity.BookingStatus;
import com.smartbus.booking.exception.ForbiddenOperationException;
import com.smartbus.booking.exception.ResourceNotFoundException;
import com.smartbus.booking.exception.SeatUnavailableException;
import com.smartbus.booking.repository.BookingPassengerRepository;
import com.smartbus.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Handles idempotent booking creation, retrieval, and cancellation.
 * Revalidates Redis seat locks before committing permanent records to MySQL.
 */
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final int ACTIVE_BOOKING_FLAG = 1;

    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository bookingPassengerRepository;
    private final SeatLockService seatLockService;

    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request) {
        // 1. Idempotency check: return existing booking if bookingRef was already processed
        Optional<Booking> existing = bookingRepository.findByBookingRef(request.bookingRef());
        if (existing.isPresent()) {
            return BookingResponse.from(existing.get());
        }

        // 2. Revalidate every requested seat in MySQL and Redis
        for (PassengerRequest passengerReq : request.passengers()) {
            boolean alreadyBooked = bookingPassengerRepository
                .existsByScheduleIdAndJourneyDateAndSeatIdAndActiveFlag(
                    request.scheduleId(),
                    request.journeyDate(),
                    passengerReq.seatId(),
                    ACTIVE_BOOKING_FLAG
                );
            if (alreadyBooked) {
                throw new SeatUnavailableException("Seat " + passengerReq.seatNumber() + " is already booked.");
            }

            boolean heldByUser = seatLockService.isLockedByUser(
                request.scheduleId(),
                request.journeyDate(),
                passengerReq.seatId(),
                request.userId()
            );
            if (!heldByUser) {
                throw new SeatUnavailableException(
                    "Seat hold expired or not held by user for seat " + passengerReq.seatNumber() + "."
                );
            }
        }

        // 3. Persist Booking + BookingPassengers atomically
        Booking booking = new Booking();
        booking.setBookingRef(request.bookingRef());
        booking.setUserId(request.userId());
        booking.setScheduleId(request.scheduleId());
        booking.setJourneyDate(request.journeyDate());
        booking.setBoardingPoint(request.boardingPoint());
        booking.setDroppingPoint(request.droppingPoint());
        booking.setBaseFare(request.baseFare());
        booking.setTaxAmount(request.taxAmount());
        booking.setConvenienceFee(request.convenienceFee());
        booking.setTotalAmount(request.totalAmount());
        booking.setStatus(BookingStatus.CONFIRMED);

        for (PassengerRequest p : request.passengers()) {
            BookingPassenger passenger = new BookingPassenger();
            passenger.setScheduleId(request.scheduleId());
            passenger.setJourneyDate(request.journeyDate());
            passenger.setSeatId(p.seatId());
            passenger.setSeatNumber(p.seatNumber());
            passenger.setPassengerName(p.passengerName());
            passenger.setAge(p.age());
            passenger.setGender(p.gender());
            passenger.setSeatFare(p.seatFare());
            passenger.setActiveFlag(ACTIVE_BOOKING_FLAG);
            booking.addPassenger(passenger);
        }

        Booking saved;
        try {
            saved = bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException ex) {
            throw new SeatUnavailableException("One or more selected seats were just booked by another user.");
        }

        // 4. Release temporary Redis locks now that MySQL holds the permanent booking
        List<Long> seatIds = request.passengers().stream()
            .map(PassengerRequest::seatId)
            .toList();
        seatLockService.releaseSeats(request.scheduleId(), request.journeyDate(), seatIds, request.userId());

        return BookingResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(BookingResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAllByOrderByCreatedAtDesc()
            .stream()
            .map(BookingResponse::from)
            .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (!booking.getUserId().equals(userId)) {
            throw new ForbiddenOperationException("You are not authorized to cancel this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return BookingResponse.from(booking);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        // Setting activeFlag to NULL frees the unique seat constraint while preserving history
        booking.getPassengers().forEach(p -> p.setActiveFlag(null));

        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved);
    }
}
