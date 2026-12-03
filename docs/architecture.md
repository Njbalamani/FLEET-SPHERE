# FLEETSPHERE – Architecture

## System shape

```
Browser (React + TypeScript + Vite)
        |
        | REST / JSON + JWT Bearer
        v
Spring Boot 3.4 application (Java 21 baseline)
        |
        |-- Security filter chain + method-level RBAC
        |-- Controllers (thin HTTP layer, DTO validation)
        |-- Services (business rules, transactions)
        |-- Repositories (Spring Data JPA / Specifications)
        |-- AOP audit aspect
        |-- Notification service
        |-- Scheduled maintenance due-date checker
        v
PostgreSQL (prod) / H2 (dev + tests)
        ^
        |
Redis optional cache for read-heavy analytics when fleet.cache.type=redis
```

## Backend packages

| Package | Responsibility |
| --- | --- |
| `auth` | Login, registration (driver-only), JWT issuance and current-user lookup. |
| `users` | User CRUD, roles, activation and password hashing. |
| `vehicles` | Registration, status lifecycle, assignments, documents and odometer tracking. |
| `drivers` | Driver profiles, licence verification, status, availability and history. |
| `trips` | Request → approve → assign → start → complete/cancel lifecycle with conflict checks. |
| `routes` | Route blueprints, history, comparison and GPS positions/simulation. |
| `fuel` | Purchases, efficiency calculations and abnormal-consumption alerts. |
| `maintenance` | Schedules, repair requests, assignment, completion, records and spare parts. |
| `shipments` | Customer shipments, trip linkage, status milestones and proof of delivery. |
| `customers` | Customer directory and lifecycle. |
| `expenses` | Cost capture, approval workflow and automatic event-generated expenses. |
| `invoices` | Invoice generation, line items, payments and settlement status. |
| `analytics` | Live dashboard metrics and monthly reporting aggregates. |
| `notifications` | User notifications, unread counts and read states. |
| `audit` | Audit log storage and querying. |
| `security` | JWT service, request filter, user details and Spring Security configuration. |
| `config` | OpenAPI, caching, scheduling and development data seeding. |
| `common` | Base entity, API response envelope, pagination, exceptions and global handler. |

## Request flow

1. React sends `Authorization: Bearer <token>` with every `/api/**` request.
2. `JwtAuthenticationFilter` validates the token and sets the security context.
3. Spring Security enforces authenticated access; `@PreAuthorize` enforces role permissions on controllers.
4. Controllers validate request DTOs with Jakarta Bean Validation.
5. Services execute transactional business operations and call repositories.
6. `@AuditLoggable` methods are intercepted by an aspect that writes structured audit entries.
7. `GlobalExceptionHandler` converts validation/domain errors into consistent JSON responses.

## Business rules enforced in services

- A vehicle must be `AVAILABLE` before assignment and may not have an active assignment.
- A driver must be verified, active and available before assignment.
- Trip assignment requires an available vehicle and an available verified driver; vehicle and driver are locked to the trip.
- Trip completion releases the vehicle and driver, applies odometer data and emits a trip expense.
- Shipment delivery creates an invoice automatically from distance-based billing.
- Fuel alerts are raised when consumption or price deviates from configured thresholds.
- Maintenance due schedules are checked by a scheduled task and raise notifications.
- Expenses require approval before inclusion in financial aggregates.
- Invoice status is recalculated from payments (`ISSUED`, `PARTIALLY_PAID`, `PAID`).

## Data and environments

- **prod**: PostgreSQL, optional Redis cache, `ddl-auto=validate`; apply `database/schema.sql`.
- **dev**: H2 in-memory database, seeded sample data, no Redis needed.
- **test**: H2 in-memory database, seeded sample data, MockMvc integration tests.

## Observability and API documentation

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

## Frontend architecture

- `src/lib/api.ts` – axios client with JWT interceptor and error normalization.
- `src/context/AuthContext.tsx` – session state, token storage and `/api/auth/me` refresh.
- `src/components/Layout.tsx` – role-aware navigation, notification badge and shell.
- `src/pages/*` – feature pages that call real backend endpoints only.
- `src/components/ui.tsx` – shared badges, modals, fields, stat cards and pagination.
- `src/types.ts` – TypeScript contracts mirroring backend DTOs.
- No mocked data, no dummy buttons and no hardcoded dashboard metrics.

## Deployment notes

- Set a strong `SECURITY_JWT_SECRET` (32+ bytes) and secure DB credentials through environment variables.
- Use `fleet.cache.type=redis` only when Redis is reachable.
- Serve the built frontend (`npm run build`) behind a reverse proxy or static host; point `VITE_API_URL` at the backend.
- Uploaded documents are stored under `fleet.storage.directory`; mount persistent storage in production.
