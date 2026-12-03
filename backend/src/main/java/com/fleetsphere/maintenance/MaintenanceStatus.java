package com.fleetsphere.maintenance;

import jakarta.persistence.Entity;

public enum MaintenanceStatus {
    PENDING, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
}
