# Online Learning Platform — Spring Cloud Microservices

A production-style microservices system for an online learning platform, built with Java 21,
Spring Boot 3.3, and Spring Cloud 2023.0. It demonstrates service discovery, an API gateway,
centralized configuration, synchronous communication with OpenFeign, asynchronous messaging with
Apache Kafka, resilience with Resilience4j, and a database-per-service persistence model.

## Technology Stack

| Concern | Technology |
| --- | --- |
| Language / build | Java 21, Maven (multi-module) |
| Framework | Spring Boot 3.3, Spring Cloud 2023.0 |
| Service discovery | Netflix Eureka |
| Edge / routing | Spring Cloud Gateway |
| Configuration | Spring Cloud Config Server (native) |
| Sync messaging | OpenFeign |
| Async messaging | Apache Kafka |
| Resilience | Resilience4j (circuit breaker, time limiter) |
| Persistence | Spring Data JPA, PostgreSQL (H2 for tests) |
| Mapping | MapStruct |
| Boilerplate | Lombok |
| Validation | Jakarta Bean Validation |
| Docs | springdoc-openapi (Swagger UI) |
| Ops | Spring Boot Actuator |
| Packaging | Docker, Docker Compose |

## Architecture

```
                                  ┌──────────────────────┐
                                  │   Config Server      │
                                  │   :8888 (native)     │
                                  └──────────┬───────────┘
                                  centralized│ config
                                             ▼
   client ──► ┌──────────────────┐    ┌──────────────────────┐
              │  API Gateway     │    │   Eureka Server      │
              │  :8080           │◄──►│   :8761 (discovery)  │
              └───────┬──────────┘    └──────────▲───────────┘
                      │ lb:// routes             │ register / discover
       ┌──────────────┼───────────────┬──────────┼───────────────┬───────────────┐
       ▼              ▼               ▼           │               ▼               ▼
 ┌───────────┐ ┌────────────┐ ┌──────────────┐   │        ┌──────────────┐ ┌────────────┐
 │   User    │ │  Course    │ │  Enrollment  │───┘        │ Notification │ │  Payment   │
 │  :8081    │ │  :8082     │ │  :8083       │            │   :8084      │ │  :8085     │
 └─────┬─────┘ └─────┬──────┘ └──────┬───────┘            └──────▲───────┘ └─────┬──────┘
       │             │          Feign │ (sync)                   │ consume       │
       │             │    ┌───────────┴───────────┐              │               │
       │             └────┤ GET /api/courses/{id} │              │               │
       │                  └───────────────────────┘              │               │
       │             ┌────────────────────────────┐              │               │
       │             │ GET /api/users/{id} (Feign) │◄────────────┘ (Enrollment)  │
       │             └────────────────────────────┘                              │
       │ userdb      │ coursedb     │ enrollmentdb        notificationdb │ paymentdb
       ▼             ▼              ▼                                  ▼ ▼
 ┌──────────────────────────────────────────────────────────────────────────────┐
 │                          PostgreSQL (database per service)                     │
 └──────────────────────────────────────────────────────────────────────────────┘

            Kafka topics (async):
            user-created          : User        ──►  Notification
            enrollment-created    : Enrollment  ──►  Notification
            payment-completed     : Payment     ──►  Notification
```

### Communication

**Synchronous (OpenFeign, via Eureka load balancing):**
- Enrollment Service → User Service (`GET /api/users/{id}`) to verify the user exists.
- Enrollment Service → Course Service (`GET /api/courses/{id}`) to verify the course exists and
  snapshot its title.

**Asynchronous (Kafka):**
- `UserCreatedEvent` — published by User Service when a user registers.
- `EnrollmentCreatedEvent` — published by Enrollment Service when an enrollment is created.
- `PaymentCompletedEvent` — published by Payment Service when a payment is processed.

The Notification Service consumes all three and stores a notification record (email is simulated
via logging).

## Project Structure

```
online-learning-platform/
├── pom.xml                      # parent (aggregator + dependency / plugin management)
├── docker-compose.yml
├── docker/postgres/init.sql     # creates one database per service
│
├── config-server/              # Spring Cloud Config Server (native, serves /config/*.yml)
├── eureka-server/              # Netflix Eureka discovery
├── api-gateway/                # Spring Cloud Gateway (routing + circuit breaker fallbacks)
│
├── user-service/               # users         (Kafka producer)
├── course-service/             # courses
├── enrollment-service/         # enrollments   (Feign clients + Kafka producer + Resilience4j)
├── notification-service/       # notifications (Kafka consumers)
└── payment-service/            # payments      (Kafka producer)
```

Every business service follows the same clean layering:

```
com.learnhub.<service>
├── <Service>Application.java
├── config/        OpenAPI, Kafka topic/consumer configuration
├── controller/    REST endpoints (thin)
├── service/       business interface + impl/ implementation
├── repository/    Spring Data JPA repositories
├── entity/        JPA entities
├── dto/           request/response records
├── mapper/        MapStruct mappers
├── event/         Kafka event records + publisher
├── client/        Feign clients + fallbacks (enrollment-service only)
└── exception/     custom exceptions + global handler
```

## Key Design Decisions

1. **Multi-module Maven build.** A single aggregator `pom.xml` lets you import the whole system
   into IntelliJ at once and run `mvn package` to build every service and run every test. Shared
   versions and the Lombok+MapStruct annotation-processor wiring live in the parent's
   `dependencyManagement` / `pluginManagement`, so child POMs stay small. The compiler is set with
   `-parameters` (needed for Spring MVC `@PathVariable`/`@RequestParam` name binding once you stop
   inheriting from `spring-boot-starter-parent`).

2. **Centralized configuration with sensible service ownership.** The Config Server runs in
   `native` mode and serves a shared `application.yml` (Eureka, Actuator, JPA, OpenAPI defaults)
   plus one file per service. Each service ships a minimal local `application.yml` that only sets
   its name and imports config from the server, with `fail-fast` + retry so it waits for the server
   to come up. Host-specific values (`DB_URL`, `KAFKA_BROKERS`, `EUREKA_URI`) are placeholders
   resolved from environment variables, which Docker Compose supplies.

3. **Database per service.** Each service owns an isolated PostgreSQL database
   (`userdb`, `coursedb`, …). For local convenience they live on one Postgres container created by
   `init.sql`; in production each would be a separate instance. No service reaches into another's
   schema — cross-service data is obtained via Feign or events.

4. **DTO + MapStruct everywhere.** Controllers speak `record` DTOs, never entities. MapStruct
   generates the mapping code at compile time, keeping the service layer free of hand-written
   boilerplate.

5. **Resilient synchronous calls.** Enrollment's Feign clients are guarded by Resilience4j circuit
   breakers with `fallbackFactory` implementations. A missing user/course (404) is mapped to a
   clean `404`, while a downstream outage trips the breaker and surfaces a `503` rather than
   cascading the failure.

6. **Event snapshots over chatty reads.** When an enrollment is created, the course title is
   snapshotted onto the enrollment row, so reads never need a second Feign hop.

7. **Global exception handling.** Each service has a `@RestControllerAdvice` that returns a
   consistent `ErrorResponse` (timestamp, status, message, path, field-level validation errors).

8. **Tests that run offline.** Unit tests use Mockito; repository tests use H2; controller tests
   use MockMvc; each service has a context-load test. A `test` Spring profile disables Eureka,
   Config import, and Kafka listeners so `mvn package` is fully self-contained.

9. **Authentication in the user service.** Passwords are hashed with BCrypt and never returned in
   responses. `POST /api/auth/login` verifies the credentials and issues a signed JWT (jjwt, HS256)
   carrying the user id, role, and name; `GET /api/auth/me` resolves a user from a bearer token.
   The JWT secret and expiry are centralized in the config server and overridable via environment
   variables. Login is opt-in — the rest of the catalog stays browsable without a token.

## Build

Requires JDK 21 and Maven 3.9+.

```bash
mvn clean package
```

This compiles all services and runs the full test suite (48 tests).

## Run with Docker Compose

```bash
# 1. Build the jars (Dockerfiles copy the built artifact)
mvn clean package

# 2. Build images and start the whole stack
docker-compose up --build
```

Startup order is handled by `depends_on` (Postgres health check) plus client-side config/discovery
retry, so the services wait for their infrastructure.

### Service endpoints

| Service | URL | Swagger UI |
| --- | --- | --- |
| API Gateway | http://localhost:8080 | — |
| Eureka dashboard | http://localhost:8761 | — |
| Config Server | http://localhost:8888 | — |
| User Service | http://localhost:8081 | http://localhost:8081/swagger-ui.html |
| Course Service | http://localhost:8082 | http://localhost:8082/swagger-ui.html |
| Enrollment Service | http://localhost:8083 | http://localhost:8083/swagger-ui.html |
| Notification Service | http://localhost:8084 | http://localhost:8084/swagger-ui.html |
| Payment Service | http://localhost:8085 | http://localhost:8085/swagger-ui.html |

All business traffic can also go through the gateway at `http://localhost:8080/api/...`.

## REST API

| Method | Endpoint (via gateway) | Description |
| --- | --- | --- |
| POST | `/api/auth/login` | Authenticate with username + password, returns a JWT |
| GET | `/api/auth/me` | Resolve the current user from the bearer token |
| POST | `/api/users` | Register a user with a password (publishes `UserCreatedEvent`) |
| GET | `/api/users/{id}` | Get a user |
| GET | `/api/users` | List users |
| POST | `/api/courses` | Create a course |
| PUT | `/api/courses/{id}` | Update a course |
| GET | `/api/courses/{id}` | Get a course |
| GET | `/api/courses` | List courses |
| POST | `/api/enrollments` | Enroll a user (Feign-validates, publishes `EnrollmentCreatedEvent`) |
| GET | `/api/enrollments/{id}` | Get an enrollment |
| GET | `/api/enrollments?userId={id}` | List a user's enrollments |
| POST | `/api/payments` | Process a payment (publishes `PaymentCompletedEvent`) |
| GET | `/api/payments/{id}` | Get a payment |
| GET | `/api/payments?userId={id}` | List a user's payments |
| GET | `/api/notifications` | List notifications |
| GET | `/api/notifications/{id}` | Get a notification |

## API Examples

All examples go through the gateway (`:8080`). You can also hit a service port directly.

```bash
# 1. Register a user  -> emits UserCreatedEvent -> Notification stores a welcome message
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"johndoe","email":"john@learnhub.com","fullName":"John Doe","password":"secret123","role":"STUDENT"}'

# 1b. Log in with those credentials -> returns a JWT and the user profile
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"johndoe","password":"secret123"}'

# 2. Create a course
curl -X POST http://localhost:8080/api/courses \
  -H "Content-Type: application/json" \
  -d '{"code":"JAVA-101","title":"Java Basics","description":"Intro to Java","instructorName":"Jane Doe","price":49.99,"published":true}'

# 3. Enroll the user into the course (Feign-validates user + course)
#    -> emits EnrollmentCreatedEvent -> Notification stores a confirmation
curl -X POST http://localhost:8080/api/enrollments \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"courseId":1}'

# 4. Process a payment -> emits PaymentCompletedEvent -> Notification stores a receipt
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"courseId":1,"amount":49.99}'

# 5. Inspect the notifications produced by the three events above
curl http://localhost:8080/api/notifications
```

### Validation example

```bash
# Missing/invalid fields produce a 400 with field-level errors
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"","email":"not-an-email","fullName":"","role":null}'
```

```json
{
  "timestamp": "2026-06-12T00:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/users",
  "validationErrors": {
    "username": "Username is required",
    "email": "Email must be valid",
    "role": "Role is required"
  }
}
```

## Stopping

```bash
docker-compose down        # stop and remove containers
docker-compose down -v     # also remove the Postgres volume
```
