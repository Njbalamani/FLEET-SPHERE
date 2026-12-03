package com.fleetsphere.notifications;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notification_user", columnList = "user_id"),
        @Index(name = "idx_notification_read", columnList = "is_read")
})
public class Notification extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "user_id")
    public User user;

    @Column(nullable = false, length = 80)
    public String type;

    @Column(nullable = false, length = 160)
    public String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String message;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    public Severity severity = Severity.INFO;

    @Column(name = "is_read", nullable = false)
    public boolean read;

    @Column(name = "related_entity_id")
    public UUID relatedEntityId;

    @Column(name = "created_at_key")
    public Instant eventAt;

    public Notification() {
    }

    public enum Severity {
        INFO, WARNING, CRITICAL
    }
}
