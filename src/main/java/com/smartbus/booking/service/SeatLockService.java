package com.smartbus.booking.service;

import com.smartbus.booking.dto.SeatLockResult;
import com.smartbus.booking.exception.SeatUnavailableException;
import com.smartbus.booking.repository.BookingPassengerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Manages temporary atomic seat holds in Redis using SET NX EX (TTL).
 * Prevents race conditions while keeping short-lived lock traffic off MySQL.
 */
@Service
@RequiredArgsConstructor
public class SeatLockService {

    private static final String LOCK_PREFIX = "lock";
    private static final int ACTIVE_BOOKING_FLAG = 1;

    private final StringRedisTemplate redisTemplate;
    private final BookingPassengerRepository bookingPassengerRepository;

    @Value("${app.seat-lock.ttl-seconds:300}")
    private long lockTtlSeconds;

    /**
     * Attempts to lock a seat atomically for the given user.
     * If the same user already holds the lock, its TTL is refreshed.
     */
    public SeatLockResult lockSeat(Long scheduleId, LocalDate journeyDate, Long seatId, Long userId) {
        boolean alreadyBooked = bookingPassengerRepository
            .existsByScheduleIdAndJourneyDateAndSeatIdAndActiveFlag(
                scheduleId, journeyDate, seatId, ACTIVE_BOOKING_FLAG
            );
        if (alreadyBooked) {
            throw new SeatUnavailableException("Seat " + seatId + " is already booked.");
        }

        String key = buildKey(scheduleId, journeyDate, seatId);
        String ownerValue = String.valueOf(userId);
        Duration ttl = Duration.ofSeconds(lockTtlSeconds);

        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, ownerValue, ttl);
        if (Boolean.TRUE.equals(acquired)) {
            return new SeatLockResult(
                scheduleId, journeyDate, seatId, "LOCKED", Instant.now().plusSeconds(lockTtlSeconds)
            );
        }

        String currentOwner = redisTemplate.opsForValue().get(key);
        if (ownerValue.equals(currentOwner)) {
            redisTemplate.expire(key, ttl);
            return new SeatLockResult(
                scheduleId, journeyDate, seatId, "LOCKED", Instant.now().plusSeconds(lockTtlSeconds)
            );
        }

        throw new SeatUnavailableException("Seat " + seatId + " is currently held by another user.");
    }

    /**
     * Releases a seat lock only if it is currently owned by the requesting user.
     */
    public void releaseSeat(Long scheduleId, LocalDate journeyDate, Long seatId, Long userId) {
        String key = buildKey(scheduleId, journeyDate, seatId);
        String currentOwner = redisTemplate.opsForValue().get(key);
        if (String.valueOf(userId).equals(currentOwner)) {
            redisTemplate.delete(key);
        }
    }

    /**
     * Releases multiple seat locks after a booking is persisted in MySQL.
     */
    public void releaseSeats(Long scheduleId, LocalDate journeyDate, Collection<Long> seatIds, Long userId) {
        for (Long seatId : seatIds) {
            releaseSeat(scheduleId, journeyDate, seatId, userId);
        }
    }

    /**
     * Verifies whether the seat is currently locked by the given user.
     */
    public boolean isLockedByUser(Long scheduleId, LocalDate journeyDate, Long seatId, Long userId) {
        String key = buildKey(scheduleId, journeyDate, seatId);
        String currentOwner = redisTemplate.opsForValue().get(key);
        return String.valueOf(userId).equals(currentOwner);
    }

    /**
     * Returns all currently locked seatIds and their owner userIds for a schedule + date.
     */
    public Map<Long, Long> getLockedSeatOwners(Long scheduleId, LocalDate journeyDate) {
        String pattern = String.format("%s:%d:%s:*", LOCK_PREFIX, scheduleId, journeyDate);
        Set<String> keys = redisTemplate.keys(pattern);
        Map<Long, Long> lockedSeats = new HashMap<>();

        if (keys == null || keys.isEmpty()) {
            return lockedSeats;
        }

        for (String key : keys) {
            String owner = redisTemplate.opsForValue().get(key);
            if (owner != null) {
                String seatPart = key.substring(key.lastIndexOf(':') + 1);
                lockedSeats.put(Long.parseLong(seatPart), Long.parseLong(owner));
            }
        }
        return lockedSeats;
    }

    private String buildKey(Long scheduleId, LocalDate journeyDate, Long seatId) {
        return String.format("%s:%d:%s:%d", LOCK_PREFIX, scheduleId, journeyDate, seatId);
    }
}
