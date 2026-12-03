package com.fleetsphere.notifications.dto;

import com.fleetsphere.notifications.Notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, String type, String title, String message,
                                   Notification.Severity severity, boolean read,
                                   UUID relatedEntityId, Instant createdAt) {
}
