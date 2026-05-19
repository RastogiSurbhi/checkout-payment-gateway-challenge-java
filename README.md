# Payment Gateway

A Spring Boot REST API that acts as a payment gateway, enabling merchants to process card payments via an acquiring bank simulator and retrieve payment details.

---

## Table of Contents

- [Quick Start](#quick-start)
- [Prerequisites](#prerequisites)
- [Running the Application](#running-the-application)
- [Running Tests](#running-tests)
- [API Reference](#api-reference)
- [Project Structure](#project-structure)
- [Architecture and Design](#architecture-and-design)
- [Testing Strategy](#testing-strategy)
- [Areas for Improvement](#areas-for-improvement)

---

## Quick Start

```bash
# 1. Clone the repository
git clone <repo-url>
cd checkout-payment-gateway-challenge-java

# 2. Start the bank simulator (requires Docker)
docker compose up -d

# 3. Run the tests (no Docker required — uses WireMock)
./gradlew test

# 4. Start the payment gateway
./gradlew bootRun
```

- Swagger UI: `http://localhost:8081/swagger-ui/index.html`
- POST a payment: `POST http://localhost:8081/api/v1/payments`
- GET a payment: `GET http://localhost:8081/api/v1/payments/{id}`

---

## Prerequisites

- Java 17+
- Gradle (wrapper included — no installation required)
- Docker (for running the bank simulator)

---

## Running the Application

### Step 1 — Start the bank simulator

```bash
docker compose up -d
```

- Bank simulator runs on: `http://localhost:8080`

### Step 2 — Start the payment gateway

```bash
./gradlew bootRun
```

- Payment Gateway API runs on: `http://localhost:8081`

---

## Running Tests

```bash
# All tests
./gradlew test

# Controller tests only
./gradlew test --tests "com.checkout.payment.gateway.controller.PaymentGatewayControllerTest"

# Integration tests only
./gradlew test --tests "com.checkout.payment.gateway.integration.PaymentIntegrationTest"

# Build and test
./gradlew clean build
```

Integration tests use WireMock and do **not** require Docker or the bank simulator to be running.

---

## API Reference

### POST /api/v1/payments — Process a Payment

```http
POST /api/v1/payments
Content-Type: application/json
```

**Request body:**

```json
{
  "cardNumber": "2222405343248877",
  "expiryMonth": 12,
  "expiryYear": 2099,
  "currency": "GBP",
  "amount": 100,
  "cvv": "123"
}
```

**Validation rules:**

| Field       | Rules                                                         |
|-------------|---------------------------------------------------------------|
| cardNumber  | Required. 14–19 numeric digits                                |
| expiryMonth | Required. Integer between 1 and 12                            |
| expiryYear  | Required. Combined month + year must be in the future         |
| currency    | Required. One of: USD, GBP, EUR                               |
| amount      | Required. Positive integer (minor currency units e.g. pence)  |
| cvv         | Required. 3–4 numeric digits                                  |

**Response — Authorized (201 Created):**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "status": "Authorized",
  "cardNumberLastFour": "8877",
  "expiryMonth": 12,
  "expiryYear": 2099,
  "currency": "GBP",
  "amount": 100
}
```

**Response — Declined (201 Created):**
```json
{
  "id": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
  "status": "Declined",
  "cardNumberLastFour": "8878",
  "expiryMonth": 12,
  "expiryYear": 2099,
  "currency": "GBP",
  "amount": 100
}
```

---

### GET /api/v1/payments/{id} — Retrieve a Payment

```http
GET /api/v1/payments/a1b2c3d4-e5f6-7890-abcd-ef1234567890
```

**Response (200 OK):**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "status": "Authorized",
  "cardNumberLastFour": "8877",
  "expiryMonth": 12,
  "expiryYear": 2099,
  "currency": "GBP",
  "amount": 100
}
```

---

### Error Responses

All errors follow a consistent shape:

```json
{ "message": "human readable message" }
```

Validation errors include field-level detail:

```json
{
  "message": "Validation failed",
  "errors": [
    "cardNumber: Card number must be 14-19 numeric characters",
    "Card expiry date must be in the future"
  ]
}
```

| Scenario                    | Status | Reason                                              |
|-----------------------------|--------|-----------------------------------------------------|
| Validation failure          | 400    | One or more request fields failed validation         |
| Payment not found           | 404    | No payment exists with the given ID                 |
| Bank rejected request       | 502    | Bank returned a 4xx — malformed bank request         |
| Bank simulator unavailable  | 503    | Bank returned 5xx after all retry attempts exhausted |
| Unexpected error            | 500    | Internal server error                               |

---

### Bank Simulator Test Card Numbers

| Last digit      | Outcome                         | Example card     |
|-----------------|---------------------------------|------------------|
| Odd (1,3,5,7,9) | Authorized                      | 2222405343248877 |
| Even (2,4,6,8)  | Declined                        | 2222405343248878 |
| Zero (0)        | Bank 503 → gateway returns 503  | 2222405343248870 |

**Example cURL commands:**

```bash
# Authorized payment
curl -X POST http://localhost:8081/api/v1/payments \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"2222405343248877","expiryMonth":12,"expiryYear":2099,"currency":"GBP","amount":100,"cvv":"123"}'

# Declined payment
curl -X POST http://localhost:8081/api/v1/payments \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"2222405343248878","expiryMonth":12,"expiryYear":2099,"currency":"GBP","amount":100,"cvv":"123"}'

# Bank unavailable (503)
curl -X POST http://localhost:8081/api/v1/payments \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"2222405343248870","expiryMonth":12,"expiryYear":2099,"currency":"GBP","amount":100,"cvv":"123"}'

# Retrieve a payment
curl http://localhost:8081/api/v1/payments/{id}
```

---

## Project Structure

```
src/main/java/com/checkout/payment/gateway/
├── PaymentGatewayApplication.java
├── configuration/
│   └── ApplicationConfiguration.java     # RestClient bean wired to bank URL
├── controller/
│   └── PaymentGatewayController.java     # HTTP layer only — no business logic
├── service/
│   ├── PaymentGatewayService.java        # Business logic and orchestration
│   └── BankClient.java                   # Bank HTTP communication + retry
├── repository/
│   ├── PaymentsRepository.java           # Repository interface
│   └── InMemoryRepository.java           # ConcurrentHashMap implementation
├── model/
│   ├── request/
│   │   └── PostPaymentRequest.java       # Merchant-facing input DTO
│   ├── response/
│   │   ├── PostPaymentResponse.java      # Merchant-facing POST response
│   │   ├── GetPaymentResponse.java       # Merchant-facing GET response
│   │   └── ErrorResponse.java           # Consistent error shape
│   ├── domain/
│   │   └── Payment.java                  # Internal domain entity
│   └── bank/
│       ├── BankPaymentRequest.java       # Bank-facing request DTO
│       └── BankPaymentResponse.java      # Bank-facing response DTO
├── enums/
│   └── PaymentStatus.java               # AUTHORIZED / DECLINED / REJECTED
├── validation/
│   ├── ValidExpiryDate.java             # Custom constraint annotation
│   └── ExpiryDateValidator.java         # Cross-field expiry validation
└── exception/
    ├── CommonExceptionHandler.java       # @ControllerAdvice — all error mapping
    ├── BankCommunicationException.java   # Bank unreachable (5xx)
    ├── BankRequestException.java         # Bank rejected request (4xx)
    └── PaymentNotFoundException.java     # Payment not found

src/test/java/com/checkout/payment/gateway/
├── controller/
│   └── PaymentGatewayControllerTest.java # Controller layer — mocked service
└── integration/
    └── PaymentIntegrationTest.java       # End-to-end with WireMock
```

---

## Architecture and Design

### Layered Architecture

The application is organised into strict layers — each with a single responsibility. No layer skips another or calls upward:

```
Controller  →  Service  →  BankClient / Repository
(HTTP)         (Logic)     (External / Storage)
```

HTTP concerns (status codes, request/response mapping) never leak into the service layer. Storage and bank communication concerns never leak into business logic.

### Separation of Concerns via DTO Pattern

**Merchant-facing DTOs** are shaped by the external merchant API contract:
- `PostPaymentRequest` — validated inbound request from merchant
- `PostPaymentResponse` / `GetPaymentResponse` — outbound merchant responses

**Bank-facing DTOs** are shaped by the acquiring bank's API contract:
- `BankPaymentRequest` — sends `expiry_date` as `MM/YYYY` (bank's expected format), `card_number`, `cvv`
- `BankPaymentResponse` — receives `authorized` boolean + `authorization_code`

**Why separate merchant DTOs from bank DTOs?**
They represent different contracts with different owners. If the bank changes their API, only `BankPaymentRequest` and its mapping change — the merchant-facing API is completely unaffected, and vice versa.

**Why separate `PostPaymentResponse` from `GetPaymentResponse`?**
They share the same shape today but have different reasons to change. A future POST response might include processing metadata that doesn't belong on the GET response. Keeping them separate prevents coupling.

**Why a separate `Payment` domain entity?**
The domain entity is shaped by internal business needs and may hold fields that are never returned to merchants (e.g. `authorizationCode`, a future `processedAt` timestamp). This ensures internal fields are never accidentally exposed in a response.

### Cross-Field Validation

Expiry validation requires both `expiryMonth` and `expiryYear` together — neither field alone is sufficient. This is implemented as a class-level constraint (`@ValidExpiryDate`) on `PostPaymentRequest` using a custom `ConstraintValidator`. The validator receives the full object and reads both fields to compute the `YearMonth` and compare it against the current month.

Field-level constraints (`@NotNull`, `@Min`/`@Max`, `@Pattern`) handle individual field rules independently. The `ExpiryDateValidator` defers to these by returning `true` when either field is null — ensuring validation error messages are not duplicated.

### Resilience — Retry with Exponential Backoff

`BankClient` uses Spring Retry's `@Retryable` to handle transient bank unavailability:

- **3 attempts** before giving up
- **Exponential backoff** starting at 500ms, doubling each retry (max 3 seconds per delay)
- **Random jitter** applied to each delay to prevent thundering-herd when multiple requests retry simultaneously
- Only retries on `BankCommunicationException` (bank 5xx) — `BankRequestException` (bank 4xx) is not retried as the same malformed request would fail again

### Security by Design

**PCI DSS considerations built into the implementation:**

- CVV is validated on the inbound request and immediately discarded — never stored, never logged
- Only the last four digits of the card number are stored and returned to merchants
- `@ToString(exclude = {"cardNumber", "cvv"})` on `PostPaymentRequest` ensures sensitive fields are suppressed if the object is ever passed to a logger
- The full card number is forwarded to the bank once and then discarded — never written to any persistent store
- `authorizationCode` from the bank is stored internally on the `Payment` domain entity but intentionally not returned in merchant responses

### API Versioning

All endpoints are prefixed with `/api/v1/`. This is a deliberate design decision — payment APIs can never break existing merchant integrations as merchants may be processing millions of transactions daily against a fixed URL.

When a breaking change is introduced (e.g. changing the `expiryMonth`/`expiryYear` fields to a combined `expiryDate` string), a new `/api/v2/payments` endpoint is added. The `/api/v1/` endpoints remain operational until merchants migrate — no merchant is forced to upgrade immediately.

### HTTP Status Code Decisions

| Decision | Rationale |
|---|---|
| **201** for authorized/declined | A payment resource is created in both cases — 201 is semantically correct |
| **400** for validation failure | One or more request fields failed validation rules |
| **404** for unknown payment ID | Standard REST semantics for a missing resource |
| **502** for bank 4xx | The bank rejected our request — this gateway is up, the outbound call failed due to a malformed request |
| **503** for bank 5xx after retries | The bank is unavailable — this gateway cannot fulfil the request due to an upstream dependency being down |

---

## Testing Strategy

### Controller Tests — `PaymentGatewayControllerTest`

Uses `@SpringBootTest` + `@MockitoBean` on `PaymentGatewayService`. Tests only the controller layer — routing, HTTP status codes, serialisation, and validation. The service is mocked so tests run fast and in complete isolation from business logic.

Covers:
- GET returns correct payment fields for known ID
- GET returns 404 for unknown ID
- GET returns 400 for non-UUID path variable
- POST returns 201 Authorized / Declined
- POST validation failure (all nulls, expired card, invalid card number, unsupported currency)
- POST returns 503 when bank is unavailable

### Integration Tests — `PaymentIntegrationTest`

Full end-to-end tests using `@WireMockTest` to stub the bank simulator on a fixed port. Loads the complete Spring application context. No internal components are mocked — the real `BankClient`, `RestClient`, `PaymentGatewayService`, and `InMemoryRepository` are all exercised.

The `bank.simulator.url` property is overridden via `@SpringBootTest(properties = ...)` to point at WireMock.

Covers:
- Full authorized flow: POST → verify response → GET → verify same payment retrieved by ID
- Full declined flow: POST → Declined status → GET retrieval
- Bank 503 triggers exactly **3 retry attempts** (verified via WireMock's `verify(3, postRequestedFor(...))`)
- Invalid request **never reaches the bank** (verified via `verify(0, postRequestedFor(...))`)
- Full card number and CVV never appear in any response body

**Why WireMock over the real Mountebank simulator for tests?**
WireMock runs in-process as part of the JUnit lifecycle — no Docker required, no external process, no port conflicts, and fully deterministic. The real Mountebank simulator is used for manual end-to-end testing via Docker Compose.

### Additional Unit Tests

- `PaymentGatewayService` — verify status mapping, `authorizationCode` null for declined, last-four extraction, repository interaction
- `ExpiryDateValidator` — boundary cases (current month invalid, next month valid, null field deferral)

---

## Areas for Improvement

### Authentication and Authorisation

In production, merchants authenticate via a JWT Bearer token. The `merchantId` extracted from token claims would be stored against each payment, and the GET endpoint would enforce that merchants can only retrieve their own payments — currently there is no such isolation.

### Idempotency

Payment APIs must handle duplicate requests safely. A network timeout may cause a merchant to retry a request already processed, resulting in a double charge. An `Idempotency-Key` header would allow the gateway to detect and deduplicate retries by storing processed request keys alongside the payment.

### Persistent Storage

Replace `InMemoryRepository` (backed by `ConcurrentHashMap`) with a JPA-backed implementation. Payments are lost on application restart in the current implementation.

### Expanded Currency Support

Currency is currently validated against a hardcoded allowlist (`USD`, `GBP`, `EUR`). A production implementation would validate against the full ISO 4217 currency code list, or a configurable list loaded from application properties or a database.

### Caching

The GET `/api/v1/payments/{id}` endpoint is a candidate for caching — payment details are immutable once created (status never changes after processing). A cache hit would avoid a repository lookup entirely.

Spring's `@Cacheable` with a short TTL (e.g. Redis-backed) would be appropriate. However, caching adds complexity (cache invalidation, consistency guarantees, infrastructure dependency) and is only worthwhile under high read volume — not necessary for this challenge scope.

### Audit Trail

Payment processing is a regulated activity. In production, every significant event should be written to an immutable audit log:

- Payment submitted (with masked card details)
- Bank request dispatched
- Bank response received (authorized/declined)
- Payment retrieved by merchant
- Retry attempts (with timestamps and delay)

This provides a forensic record for dispute resolution, fraud investigation, and regulatory compliance.

### Observability

- Structured JSON logging for log aggregation pipelines
- Micrometer metrics for payment success/failure rates and bank response latency
- Distributed tracing (OpenTelemetry) for request correlation
- Health endpoint already available via Spring Boot Actuator at `/actuator/health`

## API Documentation
For documentation openAPI is included, and it can be found under the following url: **http://localhost:8081/swagger-ui/index.html**