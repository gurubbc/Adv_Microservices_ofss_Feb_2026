package com.ofss.notificationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Notification Service (Kafka Consumer) — Lab 05.
 *
 * This service listens to the "order-events" Kafka topic and processes
 * each event asynchronously. When it receives an ORDER_CREATED event,
 * it simulates sending a notification (email, SMS, push notification).
 *
 * Key benefit of event-driven architecture:
 *   - order-service does NOT need to know notification-service exists
 *   - notification-service can be added/removed without changing order-service
 *   - Multiple consumers can independently process the same events
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
