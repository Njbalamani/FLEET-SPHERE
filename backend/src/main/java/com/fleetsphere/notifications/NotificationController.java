package com.fleetsphere.notifications;

import com.fleetsphere.common.ApiResponse;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.notifications.dto.NotificationResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<NotificationResponse> list(Pageable pageable) {
        return service.listMine(pageable);
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount() {
        return ApiResponse.ok(service.unreadCount());
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse read(@PathVariable UUID id) {
        return service.markRead(id);
    }

    @PatchMapping("/read-all")
    public ApiResponse<String> readAll() {
        service.markAllRead();
        return ApiResponse.ok("All notifications marked as read");
    }
}
