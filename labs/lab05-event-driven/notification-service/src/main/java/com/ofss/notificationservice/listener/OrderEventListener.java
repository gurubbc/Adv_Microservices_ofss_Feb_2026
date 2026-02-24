package com.ofss.notificationservice.listener;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OrderEventListener — Kafka consumer for the "order-events" topic.
 *
 * @KafkaListener subscribes to the topic and invokes processOrderEvent()
 * for each message. Spring Kafka manages the consumer thread pool,
 * offset tracking, and error handling.
 *
 * Consumer Group: "notification-group"
 * Each consumer group receives every message exactly once.
 * Multiple notification-service instances share the partitions.
 */
@Component
@Slf4j
public class OrderEventListener {

    // In-memory notification log (for demo purposes — would be a DB in prod)
    private final List<Map<String, Object>> notificationLog = new CopyOnWriteArrayList<>();

    /**
     * Processes ORDER_CREATED events from Kafka.
     *
     * @KafkaListener configuration:
     *   topics       — the Kafka topic to subscribe to
     *   groupId      — consumer group (all instances share the same group)
     *   containerFactory — uses the factory configured in application.yml
     *
     * @Payload     — the deserialized message value (our JSON event string)
     * @Header      — metadata headers from Kafka (partition, offset, etc.)
     */
    @KafkaListener(
        topics = "order-events",
        groupId = "notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void processOrderEvent(
            @Payload String eventJson,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("╔══════════════════════════════════════════════════════╗");
        log.info("║ Received event from Kafka                            ║");
        log.info("║  Topic: {}  Partition: {}  Offset: {}", topic, partition, offset);
        log.info("║  Payload: {}", eventJson);
        log.info("╚══════════════════════════════════════════════════════╝");

        try {
            // Parse the event type from the JSON string
            // In production, use Jackson for proper deserialization
            String eventType = extractField(eventJson, "eventType");
            String orderId = extractField(eventJson, "orderId");
            String customerId = extractField(eventJson, "customerId");

            if ("ORDER_CREATED".equals(eventType)) {
                sendOrderConfirmation(orderId, customerId, eventJson);
            } else {
                log.warn("Unknown event type: {}. Skipping.", eventType);
            }

            // Record the processed notification
            notificationLog.add(Map.of(
                "orderId", orderId,
                "customerId", customerId,
                "eventType", eventType,
                "processedAt", LocalDateTime.now().toString(),
                "topic", topic,
                "partition", partition,
                "offset", offset
            ));

        } catch (Exception e) {
            // In production, use a Dead Letter Topic (DLT) for failed messages
            log.error("Failed to process event: {}. Error: {}", eventJson, e.getMessage(), e);
            // Re-throwing would cause Kafka to retry based on SeekToCurrentErrorHandler config
        }
    }

    /**
     * Simulates sending an order confirmation notification.
     * In production, this would call an email/SMS/push notification service.
     */
    private void sendOrderConfirmation(String orderId, String customerId, String eventJson) {
        log.info("📧 Sending ORDER CONFIRMATION notification:");
        log.info("   To: {} (Customer ID)", customerId);
        log.info("   Subject: Order #{} Confirmed", orderId);
        log.info("   Body: Your order #{} has been received and is being processed.", orderId);
        log.info("   ✅ Notification sent successfully");
    }

    /**
     * Simple JSON field extractor without external library dependency.
     * Parses: "fieldName":"value" or "fieldName":numericValue
     */
    private String extractField(String json, String fieldName) {
        String searchKey = "\"" + fieldName + "\":";
        int start = json.indexOf(searchKey);
        if (start == -1) return "UNKNOWN";
        start += searchKey.length();

        // Handle quoted string values
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return json.substring(start + 1, end);
        }
        // Handle numeric values
        int end = json.indexOf(',', start);
        if (end == -1) end = json.indexOf('}', start);
        return json.substring(start, end).trim();
    }

    /**
     * GET /api/notifications — returns the in-memory notification log.
     * Exposed via a separate controller in a real application.
     */
    public List<Map<String, Object>> getNotificationLog() {
        return new ArrayList<>(notificationLog);
    }
}
