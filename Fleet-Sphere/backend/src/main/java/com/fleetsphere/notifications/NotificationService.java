package com.fleetsphere.notifications;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.notifications.dto.NotificationResponse;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository repository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    public void createForUser(UUID userId, String type, String title, String message,
                              Notification.Severity severity, UUID relatedEntityId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        save(user, type, title, message, severity, relatedEntityId);
    }

    public void createForRole(Role role, String type, String title, String message,
                              Notification.Severity severity, UUID relatedEntityId) {
        for (User user : userRepository.findAll()) {
            if (user.role == role && user.active) {
                save(user, type, title, message, severity, relatedEntityId);
            }
        }
    }

    public void createForRoles(List<Role> roles, String type, String title, String message,
                               Notification.Severity severity, UUID relatedEntityId) {
        roles.forEach(role -> createForRole(role, type, title, message, severity, relatedEntityId));
    }

    private void save(User user, String type, String title, String message,
                      Notification.Severity severity, UUID relatedEntityId) {
        Notification notification = new Notification();
        notification.user = user;
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.severity = severity == null ? Notification.Severity.INFO : severity;
        notification.relatedEntityId = relatedEntityId;
        notification.eventAt = Instant.now();
        repository.save(notification);
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> listMine(Pageable pageable) {
        User user = currentUser();
        return PagedResponse.from(repository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(NotificationService::toResponse));
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        User user = currentUser();
        return repository.countByUserIdAndReadFalse(user.getId());
    }

    public NotificationResponse markRead(UUID id) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        User user = currentUser();
        if (notification.user == null || !notification.user.getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification not found: " + id);
        }
        notification.read = true;
        return toResponse(repository.save(notification));
    }

    public void markAllRead() {
        User user = currentUser();
        repository.findByUserIdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged())
                .forEach(notification -> notification.read = true);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
    }

    public static NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.type, notification.title,
                notification.message, notification.severity, notification.read,
                notification.relatedEntityId, notification.getCreatedAt());
    }
}
