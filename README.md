# SmartBus — Booking & Seat Locking Service (`SeatLockingService`)

Spring Boot microservice responsible for **seat availability, temporary seat locking (5-minute TTL), idempotent booking creation, and booking cancellation** in the **SmartBus** Online Bus Ticket Booking System.

---

## Architecture Role

Part of the SmartBus microservices architecture (routed via Spring Cloud API Gateway):

- **User Service** (Spring Boot) — Auth, JWT, roles, profiles
- **Bus Service** (Spring Boot) — Buses, routes, schedules, search
- **Booking & Seat Locking Service** *(this repo)* — Seat map, Redis seat locks, bookings, cancellations
- **Payment Service** (.NET) — Payments, refunds, idempotency
- **Notification Service** (.NET) — Email & ticket confirmation

---

## Tech Stack

- **Java + Spring Boot** (Web, Validation, Data JPA, Data Redis)
- **Redis** — Temporary 5-minute atomic seat holds (`SET NX EX 300`)
- **MySQL** — Persistent bookings & passenger records (`UNIQUE` constraint preventing double-booking)
- **Maven** — Build & dependency management

---

## Key Features & Design Rules

1. **Atomic Seat Locking (Redis):**
   - `SET lock:{scheduleId}:{journeyDate}:{seatId} {userId} NX EX 300`
   - Prevents two users from locking the same seat simultaneously.
   - Automatically expires after **5 minutes** (`300s`) without needing cleanup jobs.
2. **Double-Booking Prevention (MySQL):**
   - `booking_passengers` enforces `UNIQUE(schedule_id, journey_date, seat_id, active_flag)`.
   - `active_flag = 1` for active bookings, `NULL` on cancellation (preserves audit history while freeing the seat for resale).
3. **Idempotent Booking Creation:**
   - Revalidates active Redis seat locks before persisting.
   - Uses `booking_ref` as an idempotency key so retries never create duplicate bookings.
4. **Environment-Driven Config:**
   - All hosts, ports, and credentials use environment variables with `localhost` defaults for local development and seamless Docker packaging later.

---

## API Endpoints (Frontend Contract)

| Method | Endpoint | Description |
| ------ | -------- | ----------- |
| `GET` | `/api/schedules/{id}/seats` | Get seat map with `AVAILABLE`, `LOCKED`, `BOOKED` statuses |
| `POST` | `/api/seats/{seatId}/lock` | Lock a seat for 5 minutes (returns `lockedUntil`) |
| `POST` | `/api/seats/{seatId}/release` | Release a held seat |
| `POST` | `/api/bookings` | Create booking (idempotent via `booking_ref`) |
| `GET` | `/api/bookings/my` | Get current user's bookings |
| `GET` | `/api/bookings/{bookingId}` | Get booking details |
| `PUT` | `/api/bookings/{bookingId}/cancel` | Cancel booking and release seats |
| `GET` | `/api/admin/bookings` | List all bookings (Admin only) |

---

## Local Prerequisites

- **Java 17+** & **Maven**
- **MySQL** running on `localhost:3306`
- **Redis** running on `localhost:6379` (via WSL `redis-server`, Memurai, or Docker)

---

## Daily Development Roadmap

- [x] Initialize repository & service documentation
- [ ] Setup Spring Boot project (`Web`, `JPA`, `MySQL`, `Redis`, `Validation`)
- [ ] Configure `application.yml` with environment variable fallbacks
- [ ] Create JPA entities (`Booking`, `BookingPassenger`) & repositories
- [ ] Implement Redis `SeatLockService` (`lock`, `release`, `getLockedSeats`)
- [ ] Implement `BookingService` (idempotency + lock revalidation + cancel)
- [ ] Build REST controllers & global exception handler (`409 Conflict`, etc.)
- [ ] Add `Dockerfile` for final multi-service deployment
