# Fleet-Sphere

**Enterprise Fleet & Logistics Management Platform**

Fleet-Sphere is a full-stack enterprise platform for managing vehicles, drivers, trips, routes, fuel, maintenance, shipments, customers, expenses, invoices, compliance, and operational analytics. It combines a secure Spring Boot REST API with a modern React + TypeScript dashboard, using live backend data across every screen.

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Tech Stack](#tech-stack)
- [System Architecture](#system-architecture)
- [Application Flow](#application-flow)
- [ER Diagram](#er-diagram)
- [Project Structure](#project-structure)
- [Requirements](#requirements)
- [Installation & Setup](#installation--setup)
- [Environment Configuration](#environment-configuration)
- [Docker Deployment](#docker-deployment)
- [API Documentation](#api-documentation)
- [Testing](#testing)
- [Deployment Notes](#deployment-notes)
- [License](#license)

---

## Overview

Fleet-Sphere is designed for logistics and fleet operations teams that need a single, role-aware command center. The platform enforces business workflows such as trip approval and dispatch, shipment delivery tracking, expense approval, invoice settlement, maintenance lifecycle management, and compliance monitoring.

> **Repository layout:** the deployable application source lives in [`Fleet-Sphere/`](Fleet-Sphere/), with a matching professional README in both the repository root and the project folder.

**Core goals:**
- Real operational data from backend APIs (no dummy actions or hardcoded dashboard values).
- Role-based access control for enterprise teams.
- Auditable, secure, and deployable architecture.
- Clear documentation for setup, operations, and extension.

---

## Key Features

| Module | Capabilities |
|---|---|
| **Authentication & RBAC** | JWT authentication, role-based authorization, secure password hashing, disabled-account enforcement. |
| **User Management** | Create/update/deactivate users, role assignment guards, self-deactivation and last-super-admin protections. |
| **Vehicle Management** | Vehicle registry, status lifecycle, driver assignment/release, odometer updates, secure document uploads. |
| **Driver Management** | Driver profiles, license verification, availability, performance scoring, activity history. |
| **Trip Management** | Request -> approve -> assign -> start -> complete/cancel workflow with conflict and ownership checks. |
| **Routes & GPS** | Route blueprints, comparison, simulation, GPS positions, map visualization. |
| **Fuel Management** | Fuel records, efficiency analytics, abnormal-consumption detection and alerts. |
| **Maintenance** | Schedules, repair requests, maintenance records, spare parts inventory, due-date notifications. |
| **Shipments & Customers** | Customer directory, shipment tracking, status milestones, proof of delivery. |
| **Expenses & Invoices** | Expense submission/approval, invoice generation, line items, payment settlement, self-approval prevention. |
| **Compliance Watch** | Vehicle registration/insurance and driver license expiry monitoring with weekly alert notifications. |
| **Reports & Exports** | CSV exports for vehicles, drivers, trips, shipments, expenses, fuel, maintenance, and invoices. |
| **Analytics Dashboard** | Live KPI cards, monthly trends, fleet distribution, recent trips/shipments from real data. |
| **Notifications & Audit** | In-app notifications, unread counts, structured audit trail for critical actions. |
| **API Docs** | OpenAPI/Swagger UI and JSON specification. |

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21+, Spring Boot 3.4, Spring Security, JWT, Spring Data JPA, Hibernate, Bean Validation |
| **Database** | H2 (dev/test), PostgreSQL (production) |
| **Cache** | Simple cache / Redis (optional) |
| **Frontend** | React 18, TypeScript, Vite, React Router, Axios |
| **UI / Visualization** | Recharts, React-Leaflet, Leaflet, Lucide React |
| **Testing** | JUnit 5, MockMvc, Spring Boot Test |
| **Build & DevOps** | Maven Wrapper, npm, Docker, Docker Compose, Nginx, GitHub Actions CI |
| **Documentation** | Swagger/OpenAPI, Mermaid diagrams, generated PostgreSQL DDL |

---

## System Architecture

```mermaid
flowchart LR
    U[User Browser] -->|HTTPS| FE[React + TypeScript Frontend]
    FE -->|REST / JSON + JWT| API[Spring Boot API]
    API --> SEC[Security Filter Chain\nJWT + RBAC]
    SEC --> CTRL[Controllers\nDTO Validation]
    CTRL --> SVC[Services\nBusiness Rules + Transactions]
    SVC --> REPO[Spring Data JPA Repositories]
    SVC --> AUD[Audit Aspect / Notifications]
    REPO --> DB[(PostgreSQL / H2)]
    SVC --> CACHE[(Redis / Simple Cache)]
    SVC --> FS[(Secure File Storage)]
    API --> DOC[Swagger / OpenAPI]
```

### Architecture Notes

- **Frontend**: Role-aware SPA with protected routes, API client interceptors, and live dashboard visualizations.
- **Backend**: Layered architecture with thin controllers, transactional services, JPA repositories, and centralized exception handling.
- **Security**: Stateless JWT authentication, method-level role checks, disabled-user token rejection, and CORS configuration.
- **Observability/Audit**: Structured audit logs for important actions; notifications for operational and compliance events.
- **Deployment**: Docker Compose stack with PostgreSQL, Redis, backend, and Nginx-served frontend.

---

## Application Flow

```mermaid
flowchart TD
    A[User Login] --> B{JWT Authenticated?}
    B -- No --> X[401 Unauthorized]
    B -- Yes --> C[Role-Based Dashboard]
    C --> D[Operations]
    C --> E[Fleet & Maintenance]
    C --> F[Finance]
    C --> G[Compliance & Reports]

    D --> D1[Create Trip Request]
    D1 --> D2[Approve Trip]
    D2 --> D3[Assign Vehicle + Driver]
    D3 --> D4[Start Trip]
    D4 --> D5[Complete / Cancel Trip]
    D5 --> D6[Update Odometer / Costs / Audit]

    D --> S1[Create Shipment]
    S1 --> S2[Track Status Updates]
    S2 --> S3[Out for Delivery]
    S3 --> S4[Proof of Delivery]

    E --> M1[Repair Request / Schedule]
    M1 --> M2[Complete Maintenance]
    M2 --> M3[Record Cost / Downtime / Parts]

    F --> F1[Submit Expense]
    F1 --> F2[Finance Approval]
    F2 --> F3[Invoice Generation / Payment]

    G --> G1[Compliance Expiry Scan]
    G1 --> G2[Weekly Alert Notifications]
    G --> G3[CSV Report Export]
```

---

## ER Diagram

```mermaid
erDiagram
    USERS ||--o| DRIVERS : "has profile"
    USERS ||--o{ AUDIT_LOGS : performs
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ VEHICLE_ASSIGNMENTS : assigned_as_driver

    VEHICLES ||--o{ VEHICLE_ASSIGNMENTS : has
    VEHICLES ||--o{ VEHICLE_DOCUMENTS : has
    VEHICLES ||--o{ TRIPS : used_on
    VEHICLES ||--o{ FUEL_RECORDS : consumes
    VEHICLES ||--o{ MAINTENANCE_SCHEDULES : due_for
    VEHICLES ||--o{ REPAIR_REQUESTS : needs
    VEHICLES ||--o{ MAINTENANCE_RECORDS : serviced

    DRIVERS ||--o{ TRIPS : drives
    ROUTES ||--o{ TRIPS : blueprints
    ROUTES ||--o{ GPS_POSITIONS : traced_by

    TRIPS ||--o{ SHIPMENTS : carries
    TRIPS ||--o{ EXPENSES : generates
    TRIPS ||--o{ FUEL_RECORDS : linked_to

    CUSTOMERS ||--o{ SHIPMENTS : owns
    CUSTOMERS ||--o{ INVOICES : billed_to
    SHIPMENTS ||--o{ INVOICES : billed_via

    REPAIR_REQUESTS ||--o| MAINTENANCE_RECORDS : completed_by
    MAINTENANCE_RECORDS ||--o{ MAINTENANCE_PARTS : uses
    SPARE_PARTS ||--o{ MAINTENANCE_PARTS : consumed_as

    INVOICES ||--o{ INVOICE_LINES : contains
    INVOICES ||--o{ PAYMENTS : settled_by
```

> Detailed ER documentation: [`docs/ER-diagram.md`](Fleet-Sphere/docs/ER-diagram.md)  
> PostgreSQL DDL: [`database/schema.sql`](Fleet-Sphere/database/schema.sql)

---

## Project Structure

```text
FLEET-SPHERE/
|-- .github/workflows/          # GitHub Actions CI pipeline
|-- Fleet-Sphere/               # Deployable application source
|   |-- backend/                # Spring Boot REST API
|   |   |-- .mvn/wrapper/       # Maven wrapper metadata
|   |   |-- src/main/java/com/fleetsphere/
|   |   |   |-- analytics/      # Dashboard/report aggregates
|   |   |   |-- audit/          # Audit log entities/services/controllers
|   |   |   |-- auth/           # Login/register/JWT auth flows
|   |   |   |-- common/         # Shared DTOs, exceptions, utilities
|   |   |   |-- compliance/     # Expiry compliance checks and alerts
|   |   |   |-- config/         # OpenAPI/cache/scheduling/seed config
|   |   |   |-- customers/      # Customer management
|   |   |   |-- drivers/        # Driver profiles and verification
|   |   |   |-- expenses/       # Expense submission and approvals
|   |   |   |-- files/          # Secure file storage and validation
|   |   |   |-- fuel/           # Fuel records and anomaly detection
|   |   |   |-- invoices/       # Invoices, line items, payments
|   |   |   |-- maintenance/    # Schedules, repairs, records, spare parts
|   |   |   |-- notifications/  # In-app notifications
|   |   |   |-- reports/        # CSV export endpoints/services
|   |   |   |-- routes/         # Routes, GPS, simulation
|   |   |   |-- security/       # JWT filter/config/user details
|   |   |   |-- shipments/      # Shipment lifecycle and tracking
|   |   |   |-- trips/          # Trip workflow/state machine
|   |   |   |-- users/          # User and role management
|   |   |   `-- vehicles/       # Vehicle lifecycle and assignments
|   |   |-- src/main/resources/ # application*.yml configs
|   |   |-- src/test/java/      # Integration and schema tests
|   |   |-- Dockerfile
|   |   |-- mvnw / mvnw.cmd
|   |   `-- pom.xml
|   |-- database/
|   |   |-- schema.sql          # Generated PostgreSQL DDL
|   |   `-- seed.sql            # Optional seed/reference SQL
|   |-- docs/
|   |   |-- architecture.md     # Architecture documentation
|   |   `-- ER-diagram.md       # Detailed ER diagram
|   |-- frontend/               # React + TypeScript app
|   |   |-- src/
|   |   |   |-- api/            # API client/config
|   |   |   |-- components/     # Layout/UI components
|   |   |   |-- context/        # Auth context
|   |   |   |-- lib/            # Helpers and formatters
|   |   |   |-- pages/          # Feature pages
|   |   |   |-- styles.css      # Global styles
|   |   |   `-- types.ts        # Shared TS types
|   |   |-- Dockerfile
|   |   |-- nginx.conf
|   |   |-- package.json
|   |   `-- vite.config.ts
|   |-- .env.example
|   |-- .gitignore
|   |-- docker-compose.yml
|   |-- LICENSE
|   `-- README.md               # Inner professional README
|-- .gitignore
|-- LICENSE
`-- README.md                   # Outer professional README
```

---
## Requirements

### Local Development

| Requirement | Recommended Version | Purpose |
|---|---:|---|
| **Java JDK** | 21+ | Run Spring Boot backend (project baseline is Java 21; newer JDKs also work) |
| **Node.js** | 20+ | Run/build React frontend |
| **npm** | 10+ | Frontend dependency management |
| **Git** | Latest | Clone and version control |
| **Docker Desktop** *(optional)* | Latest | Run full stack with PostgreSQL/Redis |
| **PostgreSQL** *(production)* | 16+ | Production database |
| **Redis** *(optional)* | 7+ | Optional cache for analytics/read-heavy paths |

### Default Local Ports

| Service | URL |
|---|---|
| Backend API | `http://localhost:8080` |
| Frontend (Vite dev) | `http://localhost:5173` |
| Frontend (Docker/Nginx) | `http://localhost:8088` |
| PostgreSQL (Docker) | `localhost:5432` |
| Redis (Docker) | `localhost:6379` |

---

## Installation & Setup

### 1. Clone the Repository

```bash
git clone https://github.com/Njbalamani/FLEET-SPHERE.git
cd FLEET-SPHERE
```

> If your local folder is named `Fleet-Sphere`, use that folder name in commands.

### 2. Backend Setup (Local Dev)

#### Windows (PowerShell / CMD)

```powershell
cd Fleet-Sphere/backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

#### macOS / Linux

```bash
cd Fleet-Sphere/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Backend starts at: `http://localhost:8080`

### 3. Frontend Setup

Open a new terminal:

```bash
cd Fleet-Sphere/frontend
npm install
npm run dev
```

Frontend starts at: `http://localhost:5173`

The Vite dev server proxies `/api/**` to `http://localhost:8080`.

### 4. Production Frontend Build

```bash
cd Fleet-Sphere/frontend
npm run build
npm run preview
```

Build output: `frontend/dist`

### 5. Demo Credentials (Dev/Seeded Profile)

| Email | Password | Role |
|---|---|---|
| `admin@fleetsphere.com` | `Admin@12345` | SUPER_ADMIN |
| `manager@fleetsphere.com` | `Manager@12345` | FLEET_MANAGER |
| `ops@fleetsphere.com` | `Ops@12345` | OPERATIONS_MANAGER |
| `finance@fleetsphere.com` | `Finance@12345` | FINANCE_OFFICER |
| `maintenance@fleetsphere.com` | `Maint@12345` | MAINTENANCE_ENGINEER |
| `driver1@fleetsphere.com` | `Driver@12345` | DRIVER |

> Change all default credentials/secrets before any real deployment.

---

## Environment Configuration

1. Copy `.env.example` and configure values for your environment/secret manager.
2. Set `SPRING_PROFILES_ACTIVE=prod` for production.
3. Provide a strong `JWT_SECRET` (required in production).
4. Configure PostgreSQL, CORS, file storage, and optional Redis/cache settings.

Key variables (see `.env.example` for full list):

```env
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:postgresql://localhost:5432/fleetsphere
DB_USERNAME=fleetsphere
DB_PASSWORD=change-me
JWT_SECRET=replace-with-a-strong-32-byte-secret
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:8088
VITE_API_URL=http://localhost:8080
```

---

## Docker Deployment

The Docker Compose stack runs PostgreSQL, Redis, backend, and Nginx frontend.

### Start Stack

```bash
cd Fleet-Sphere
JWT_SECRET=replace-with-a-strong-32-byte-secret docker compose up --build
```

### Windows PowerShell

```powershell
cd Fleet-Sphere
$env:JWT_SECRET="replace-with-a-strong-32-byte-secret"
docker compose up --build
```

### Access

- Frontend: `http://localhost:8088`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### Notes

- Fresh PostgreSQL volumes apply `database/schema.sql` and `database/seed.sql`.
- Demo data seeding can be controlled by `FLEET_SEED_ENABLED`.
- For real production, disable demo seeding and use secure secrets.

---

## API Documentation

| Resource | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Health Check | `http://localhost:8080/actuator/health` |

### Main API Prefixes

`/api/auth`, `/api/users`, `/api/vehicles`, `/api/drivers`, `/api/trips`, `/api/routes`, `/api/fuel`, `/api/maintenance`, `/api/shipments`, `/api/customers`, `/api/expenses`, `/api/invoices`, `/api/analytics`, `/api/compliance`, `/api/reports`, `/api/notifications`, `/api/audit-logs`

---

## Testing

### Backend Tests

```bash
cd Fleet-Sphere/backend
# Windows
.\mvnw.cmd test
# macOS/Linux
./mvnw test
```

### Frontend Build Check

```bash
cd Fleet-Sphere/frontend
npm run build
```

### Current Automated Coverage

- Integration tests cover authentication, dashboard analytics, vehicle assignment, trip lifecycle, route comparison, expense approval, shipment delivery, maintenance completion, compliance listing, CSV report export, RBAC/security guards, schema export, and unauthenticated access.

---

## Deployment Notes

### GitHub Repository

Repository: [https://github.com/Njbalamani/FLEET-SPHERE](https://github.com/Njbalamani/FLEET-SPHERE)

### Recommended Production Checklist

- [ ] Set strong `JWT_SECRET` and rotate credentials.
- [ ] Use PostgreSQL with managed backups.
- [ ] Disable demo seed data (`FLEET_SEED_ENABLED=false`).
- [ ] Configure CORS for trusted origins only.
- [ ] Serve frontend behind HTTPS (Nginx/CDN).
- [ ] Store uploads in secure persistent storage.
- [ ] Enable monitoring/log aggregation.
- [ ] Run CI tests before deployment.

### CI

GitHub Actions workflow: `.github/workflows/ci.yml`
- Backend: Maven tests
- Frontend: npm ci + production build

---

## License

This project is licensed under the **MIT License**. See the [LICENSE](Fleet-Sphere/LICENSE) file for details.

**Copyright (c) 2026 N J Bala Manikantan**
