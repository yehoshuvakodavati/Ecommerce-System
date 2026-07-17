package com.commerceflow.notification.controller;

import com.commerceflow.common.dto.ApiResponse;
import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.notification.dto.NotificationPreferenceResponse;
import com.commerceflow.notification.dto.NotificationResponse;
import com.commerceflow.notification.dto.UpdateNotificationPreferenceRequest;
import com.commerceflow.notification.security.UserContextResolver;
import com.commerceflow.notification.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserContextResolver userContextResolver;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        return ResponseEntity.ok(ApiResponse.success(notificationService.getUserNotifications(userId, page, size)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        return ResponseEntity.ok(ApiResponse.success(notificationService.getUnreadCount(userId)));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id, HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        notificationService.markRead(userId, id);
        return ResponseEntity.ok(ApiResponse.success(null, "Marked as read"));
    }

    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead(HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        int updated = notificationService.markAllRead(userId);
        return ResponseEntity.ok(ApiResponse.success(null, "Marked " + updated + " notifications as read"));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationPreferenceResponse>> getPreferences(HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        return ResponseEntity.ok(ApiResponse.success(notificationService.getPreferences(userId)));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationPreferenceResponse>> updatePreferences(
            @Valid @RequestBody UpdateNotificationPreferenceRequest body,
            HttpServletRequest request) {
        Long userId = userContextResolver.requireUserId(request);
        return ResponseEntity.ok(ApiResponse.success(notificationService.updatePreferences(userId, body)));
    }
}
