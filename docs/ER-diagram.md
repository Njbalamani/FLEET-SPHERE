# FLEETSPHERE – Entity Relationship Diagram

The diagram focuses on the core operational entities. Audit logs, notifications and GPS history are appended at the end.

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
    VEHICLES ||--o{ FUEL_ALERTS : raises
    VEHICLES ||--o{ MAINTENANCE_SCHEDULES : due_for
    VEHICLES ||--o{ REPAIR_REQUESTS : needs
    VEHICLES ||--o{ MAINTENANCE_RECORDS : serviced

    DRIVERS ||--o{ TRIPS : drives
    DRIVERS ||--o{ DRIVER_ACTIVITIES : logs
    ROUTES ||--o{ TRIPS : blueprints
    ROUTES ||--o{ ROUTE_HISTORY : versioned_by
    ROUTES ||--o{ GPS_POSITIONS : traced_by

    TRIPS ||--o{ SHIPMENTS : carries
    TRIPS ||--o{ EXPENSES : generates
    TRIPS ||--o{ FUEL_RECORDS : linked_to
    TRIPS ||--o{ GPS_POSITIONS : tracked_by

    CUSTOMERS ||--o{ SHIPMENTS : owns
    CUSTOMERS ||--o{ INVOICES : billed_to
    SHIPMENTS ||--o{ INVOICES : billed_via

    REPAIR_REQUESTS ||--o| MAINTENANCE_RECORDS : completed_by
    MAINTENANCE_RECORDS ||--o{ MAINTENANCE_PARTS : uses
    SPARE_PARTS ||--o{ MAINTENANCE_PARTS : consumed_as

    INVOICES ||--o{ INVOICE_LINES : contains
    INVOICES ||--o{ PAYMENTS : settled_by
    EXPENSES ||--o| VEHICLES : charged_to
```

## Entity summary

| Table | Purpose |
| --- | --- |
| `users` | Identity, role, contact details and BCrypt password hash. |
| `drivers` | Licence, verification status, availability and performance score. |
| `driver_activities` | Verification, assignment and status events. |
| `vehicles` | VIN, registration, category, status, odometer and insurance. |
| `vehicle_assignments` | Historical and active driver-to-vehicle assignments. |
| `vehicle_documents` | Securely stored registration, insurance and permit files. |
| `routes` | Reusable origin/destination blueprint with coordinates and toll cost. |
| `route_history` | Change history for route definitions. |
| `gps_positions` | Recorded or simulated vehicle positions. |
| `trips` | Dispatch lifecycle with schedule, assignment and completion fields. |
| `shipments` | Customer deliveries with tracking number and delivery proof. |
| `customers` | Billing and shipment customers. |
| `fuel_records` | Purchases with liters, price, odometer and amount. |
| `fuel_alerts` | Abnormal consumption or price alerts. |
| `maintenance_schedules` | Preventive service due dates and odometer triggers. |
| `repair_requests` | Reported faults with priority and assignment. |
| `maintenance_records` | Completed workshop work with cost and downtime. |
| `spare_parts` / `maintenance_parts` | Inventory and usage on completed repairs. |
| `expenses` | Operational costs with approval state and source linkage. |
| `invoices` / `invoice_lines` / `payments` | Billing and settlement. |
| `notifications` | Per-user operational alerts. |
| `audit_logs` | Structured action trail with actor, entity and IP. |

Full generated PostgreSQL DDL: [`../database/schema.sql`](../database/schema.sql).
