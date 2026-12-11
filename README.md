# Event Ticket Booking — Spring Boot Microservices

A moderate learning project: three independent business services plus Eureka and a gateway. Java 21, Spring Boot 3.5.3, Spring Cloud 2025.0.0, Maven. No frontend or real payment integration.

## Architecture

Client → Gateway (8080) → Event (8081), Booking (8082), Payment (8083). All register with Eureka (8761). Booking calls Event and Payment via OpenFeign and discovery. Each business service owns a separate MySQL database.

## Start locally (Windows PowerShell or terminal)

Install JDK 21 and Maven 3.9+, then from this root:

```sh
mvn clean package
```

Open five terminals at the root and start in this order:

```sh
java -jar discovery-server/target/discovery-server-1.0.0.jar
java -jar event-service/target/event-service-1.0.0.jar
java -jar payment-service/target/payment-service-1.0.0.jar
java -jar booking-service/target/booking-service-1.0.0.jar
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

Start MySQL first with `docker compose up -d mysql`, then wait until it is healthy. Compose publishes MySQL at `localhost:3406` (container port 3306), with username `root` and password `root` by default. Override `DB_URL`, `DB_USER`, and `DB_PASSWORD` when needed. Wait for registration at http://localhost:8761 before sending requests. IntelliJ: open root pom.xml and run the five Application classes instead. The Dockerfile can build any module with `docker build --build-arg MODULE=event-service -t event-service .`; container networking is not configured by the local quickstart.

## Test with Postman

Import `EventBooking.postman_collection.json`. Run Create Event first, then successful booking, failed booking, and event details. The collection captures IDs automatically. Change the event date to a future date if necessary. Expected: 10 initial seats, success consumes 2, simulated payment failure releases 2, final availability 8. No actual payment is charged.

| Method | Path | Purpose |
|---|---|---|
| POST | /api/events | Create event |
| GET | /api/events | List events |
| GET | /api/events/{id} | View event and stock |
| POST | /api/bookings | Reserve, charge, confirm or compensate |
| GET | /api/bookings | List bookings |
| GET | /api/bookings/{id} | Inspect booking state |
| POST | /api/bookings/{id}/retry | Resume a pending workflow |
| GET | /api/payments/{bookingId} | Inspect simulated payment |

Internal reservation and charge endpoints are also reachable in this demo; do not expose this gateway publicly. No authentication, cancellation/refunds, distributed transactions, production security, or automatic recovery worker. A failed/ambiguous HTTP call leaves a pending booking, which can be retried manually; it must not be treated as a confirmed booking. Payment attempts and reservation operations use booking IDs to avoid duplicate side effects. Creating a new booking request is NOT idempotent. The demo assumes a single instance of booking and payment services. A pessimistic event-row lock prevents overselling. Reservation records remain HELD for confirmed bookings to represent consumed inventory. There is no expiry policy. These are deliberate scope limitations.

## Spring Boot learning path

1. Application entry point: component scanning and auto-configuration.
2. Controller: embedded Tomcat, DispatcherServlet, JSON conversion and validation.
3. Service: constructor injection, IoC and business logic.
4. Repository: Spring Data generates implementation; Hibernate maps entity fields.
5. EventService.reserve: @Transactional and pessimistic row locking.
6. BookingService.retry: local commits, HTTP calls and compensating release; no global transaction.
7. Feign interfaces: generated HTTP client proxies, Eureka discovery and load balancing.
8. Gateway: reactive routing, separate from business logic.
9. Actuator: http://localhost:8081/actuator/health (likewise 8082/8083).
10. Stop Payment Service, create booking, restart Payment Service, retry the pending booking to see recovery.

The application is a local educational prototype, not production-ready. No live build verification is implied by this README.

## Resilience

- Booking Service applies retries, circuit breakers, and bulkheads to Event and Payment calls.
- Transient downstream failures leave the booking in a persisted pending state so it can be retried safely.
- The API Gateway uses connect/response timeouts, safe GET retries, and circuit breakers.
- If a downstream service is unavailable, the gateway returns HTTP 503 with a JSON fallback response.
- Circuit-breaker health is exposed through `/actuator/health`.
