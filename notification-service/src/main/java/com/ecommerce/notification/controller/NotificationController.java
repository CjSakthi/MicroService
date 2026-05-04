package com.ecommerce.notification.controller;

import com.ecommerce.common.dto.NotificationDto;
import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.notification.entity.Notification;
import com.ecommerce.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Notification>> sendNotification(
            @RequestBody NotificationDto dto) {
        log.info("Received notification request for user {}", dto.getUserId());
        Notification notification = notificationService.sendNotification(dto);
        return ResponseEntity.ok(ApiResponse.success("Notification sent", notification));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<Notification>>> getNotificationsByUser(
            @PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getNotificationsByUserId(userId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Notification>>> getAllNotifications() {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getAllNotifications()));
    }
}
