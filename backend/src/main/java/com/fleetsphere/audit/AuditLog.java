package com.fleetsphere.audit;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_created", columnList = "created_at"),
        @Index(name = "idx_audit_entity", columnList = "entity_type,entity_id")
})
class AuditLog extends BaseEntity {

    @Column(name = "actor_email", length = 160)
    String actorEmail;

    @Column(nullable = false, length = 80)
    String action;

    @Column(name = "entity_type", nullable = false, length = 80)
    String entityType;

    @Column(name = "entity_id", length = 80)
    String entityId;

    @Column(columnDefinition = "TEXT")
    String details;

    @Column(name = "ip_address", length = 64)
    String ipAddress;

    AuditLog() {
    }
}

@Repository
interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}

record AuditLogResponse(UUID id, String actorEmail, String action, String entityType, String entityId,
                        String details, String ipAddress, Instant createdAt) {
}
