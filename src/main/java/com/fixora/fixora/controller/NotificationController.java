package com.fixora.fixora.controller;

import com.fixora.fixora.dto.response.ApiMessageResponse;
import com.fixora.fixora.dto.response.NotificationListResponse;
import com.fixora.fixora.dto.response.NotificationResponse;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.util.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<NotificationListResponse> listMyNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                notificationService.getMyNotifications(SecurityUtils.getCurrentUserId(), page, size));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(SecurityUtils.getCurrentUserId(), id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiMessageResponse> markAllAsRead() {
        int updated = notificationService.markAllAsRead(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(new ApiMessageResponse(true, updated + " notification(s) marked as read."));
    }
}
