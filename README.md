# Travel Booking Mini Demo

A small full-stack demo for an **ASE-style travel-booking scenario**. It shows an
Angular frontend talking to a Spring Boot REST API while the backend guarantees
that the same flight seat cannot be booked twice, even under concurrent
requests.

The project is intentionally compact: it demonstrates **frontend-backend
integration**, **JDBC/database correctness**, meaningful **409 Conflict** errors,
and testable booking behavior rather than trying to become a full travel
platform.

> 中文说明请见 [README.zh.md](README.zh.md)

| Layer    | Tech                                                        |
| -------- | ----------------------------------------------------------- |
| Backend  | Java 21 · Spring Boot 3 · Spring JDBC (`JdbcTemplate`) · H2 |
| Frontend | Angular (standalone components, signals)                    |
| Tests    | JUnit 5 · MockMvc · `TestRestTemplate` concurrency test     |
| API docs | OpenAPI 3 via springdoc (Swagger UI)                        |
| Runtime  | Docker Compose                                              |

## Key implementation files

- [`schema.sql`](backend/src/main/resources/schema.sql) — `UNIQUE (flight_id, seat_no)`
  is the final guard against duplicate bookings.
- [`BookingService.java`](backend/src/main/java/com/demo/travelbooking/booking/BookingService.java)
  — inserts first and translates duplicate key errors into a domain conflict.
- [`ConcurrentBookingTest.java`](backend/src/test/java/com/demo/travelbooking/ConcurrentBookingTest.java)
  — fires concurrent real HTTP requests and proves only one request can win.
- [`frontend/src/app/seat-map/`](frontend/src/app/seat-map/) — Angular seat map,
  booking form, success handling, and 409 conflict feedback.

```
┌────────────────┐  HTTP (dev proxy /api → :8080)  ┌──────────────────────────┐
│    Angular     │ ───────────────────────────────▶│       Spring Boot        │
│  flight list   │      GET  /api/flights          │  Controller → Service    │
│   seat map     │      POST /api/bookings         │  → JdbcTemplate → H2     │
└────────────────┘ ◀─────────────────────────────── │  UNIQUE(flight_id,seat) │
                        201 Created / 409 Conflict  └──────────────────────────┘
```

## Quick start

Run both services with Docker:

```bash
docker compose up --build
```

Open <http://localhost:4200>. The frontend container serves the Angular app and
proxies `/api` requests to the backend container. Swagger UI is available at
<http://localhost:8080/swagger-ui.html>.

For local development without Docker:

Backend (port 8080, no local database needed — H2 runs in memory):

```bash
cd backend
./mvnw spring-boot:run
```

Frontend (port 4200, proxies `/api` to the backend):

```bash
cd frontend
npm install
npm start
```

Open <http://localhost:4200>. Swagger UI: <http://localhost:8080/swagger-ui.html>,
H2 console: <http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:mem:travelbooking`, user `sa`).

## REST API

| Method | Path                | Description                                             |
| ------ | ------------------- | ------------------------------------------------------- |
| GET    | `/api/flights`      | All flights with `seatsTotal` / `seatsBooked` counters  |
| GET    | `/api/flights/{id}` | One flight including the full seat map (`booked` flags) |
| POST   | `/api/bookings`     | Book a seat → `201`, `409`, `404` or `400`              |
| GET    | `/api/bookings`     | All bookings (shown in the Recent bookings panel)       |

```bash
curl http://localhost:8080/api/flights

curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightId": 1, "seatNo": "3C", "passengerName": "Ada Lovelace"}'
# → 201 Created

# run the same command again:
# → 409 Conflict {"title":"Seat already booked","detail":"Seat 3C on flight 1 is already booked"}
```

Errors are returned as RFC 7807 problem details (`GlobalExceptionHandler`).

## How double-booking is prevented

The naive approach — *check whether the seat is free, then insert* — has a race
window: two requests can both pass the check before either inserts. This demo
closes that window at the **database** level:

1. **UNIQUE constraint** — `booking` has `UNIQUE (flight_id, seat_no)`
   ([schema.sql](backend/src/main/resources/schema.sql)). Whatever the
   application does, the database physically cannot store the same seat twice.
2. **Canonical seat numbers** — the service rebuilds the seat string in one
   canonical form before inserting (`"02a"` → `"2A"`), so every request for the
   same physical seat produces the same string and the constraint always
   applies.
3. **Insert-first, no pre-check** — `BookingService.book()` runs in a
   transaction and inserts directly. If the constraint fires, Spring translates
   the SQL error into `DuplicateKeyException`, which the service converts into
   the domain exception `SeatAlreadyBookedException`.
4. **Meaningful API error** — `GlobalExceptionHandler` maps that exception to
   **409 Conflict**, and the Angular UI tells the user someone else was faster
   and refreshes the seat map.

Proven by [ConcurrentBookingTest](backend/src/test/java/com/demo/travelbooking/ConcurrentBookingTest.java):
20 threads fire real HTTP requests for the same seat at once — exactly **one**
gets `201`, the other 19 get `409`, and the table contains exactly one row.

Alternatives worth discussing (and why they were not chosen here):

| Strategy                          | Trade-off                                                              |
| --------------------------------- | ---------------------------------------------------------------------- |
| `SELECT … FOR UPDATE` (pessimistic) | Works, but adds locking/serialization cost; useful for multi-row logic |
| Version column (optimistic)       | Fits *updating* a shared row; a booking is an *insert*, so a UNIQUE key is the natural fit |
| In-memory lock (`synchronized`)   | Breaks as soon as the service runs with more than one instance         |

The UNIQUE constraint also remains correct when the service is scaled to
multiple instances, because the guarantee lives in the shared database, not in
application memory.

## Tests

```bash
cd backend
./mvnw test          # 14 tests: API integration + concurrency

cd frontend
npm test -- --watch=false
npm run build
```

- `BookingApiIntegrationTest` — MockMvc against the seeded H2 database: flight
  list, seat map, `201`, `409`, `404` (unknown flight), `400` (validation and
  seats outside the seat map), seat canonicalization (`3c` → `3C`, `04A` cannot
  bypass the constraint) and passenger-name trimming. `@Transactional` rolls
  every test back.
- `ConcurrentBookingTest` — the 20-thread race described above, over real HTTP
  on a random port.

## Try the race yourself

1. Start backend and frontend, open <http://localhost:4200> in **two** browser
   windows side by side.
2. In both windows open the same flight and click the same free seat.
3. Book it in window 1 → success, seat turns gray.
4. Book it in window 2 → *“Seat ... is already booked — someone else was faster.
   Seat map refreshed.”*

That short demo is the point of the project: the Angular UI shows the race, but
the correctness guarantee lives in the database and is verified by a backend
concurrency test.

## Project structure

```
backend/
  src/main/java/com/demo/travelbooking/
    flight/    Flight, FlightRepository (JdbcTemplate), FlightService, FlightController
    booking/   Booking, BookingRepository, BookingService (@Transactional), BookingController
    common/    GlobalExceptionHandler (RFC 7807), CorsConfig, OpenApiConfig
  src/main/resources/   application.yml, schema.sql (UNIQUE constraint), data.sql
  src/test/java/        BookingApiIntegrationTest, ConcurrentBookingTest
  Dockerfile
frontend/
  src/app/
    booking-api.service.ts   HttpClient wrapper for the REST API
    flight-list/             flight table, selects a flight
    seat-map/                seat grid, booking form, load/409 error handling
    recent-bookings/         table of the latest bookings
  Dockerfile
  nginx.conf                 serves the Angular build and proxies /api
  proxy.conf.json            /api → http://localhost:8080 in development
docker-compose.yml           backend + frontend runtime
```

## Extension notes

This demo is intentionally a single service, but it maps directly onto the
larger travel-booking architecture (flight service, hotel service, ~5
microservices):

- **API-first** — the OpenAPI document served at `/v3/api-docs` would become the
  contract each service is built against.
- **Hotel booking** — a `hotel-service` with `UNIQUE (room_id, night)` applies
  the exact same consistency pattern to rooms and dates.
- **Cross-service trips** — booking flight + hotel atomically needs a saga
  (book flight → book hotel → compensate/cancel the flight if the hotel fails),
  since a single ACID transaction no longer spans both databases.
- **Per-service databases** — each service keeps its own schema; the UNIQUE
  constraint stays the local last line of defense in every one of them.
