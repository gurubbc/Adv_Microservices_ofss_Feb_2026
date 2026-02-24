package com.ofss.notificationservice.controller;

import com.ofss.notificationservice.listener.OrderEventListener;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * NotificationController — exposes the notification log via REST.
 * Useful for verifying that events were consumed during the lab demo.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final OrderEventListener orderEventListener;

    /**
     * GET /api/notifications
     * Returns all notifications that have been processed from Kafka events.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getNotifications() {
        var log = orderEventListener.getNotificationLog();
        return ResponseEntity.ok(Map.of(
                "notifications", log,
                "count", log.size()
        ));
    }
}
