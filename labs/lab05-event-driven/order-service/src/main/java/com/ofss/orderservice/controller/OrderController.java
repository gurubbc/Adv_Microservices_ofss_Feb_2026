package com.ofss.orderservice.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

/**
 * OrderController — REST API that publishes events to Kafka.
 *
 * When an order is created, an "OrderCreatedEvent" is published to the
 * Kafka topic "order-events". The notification-service consumes this event
 * asynchronously and sends a confirmation notification.
 *
 * This demonstrates the core event-driven pattern:
 *   - Services communicate via events (not direct HTTP calls)
 *   - Producer and consumer are completely decoupled
 *   - The broker (Kafka) guarantees delivery and ordering
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    /** Topic name — must match the consumer's @KafkaListener topic */
    private static final String ORDER_EVENTS_TOPIC = "order-events";

    /**
     * KafkaTemplate is Spring's high-level Kafka producer.
     * Key: String (order ID), Value: String (JSON event)
     */
    private final KafkaTemplate<String, String> kafkaTemplate;

    private final AtomicLong idSequence = new AtomicLong(1);
    private final Map<Long, Map<String, Object>> orders = new HashMap<>();

    /**
     * POST /api/orders
     * Creates an order and publishes an OrderCreatedEvent to Kafka.
     *
     * Request body:
     * { "customerId": "CUST-001", "productId": "PROD-001", "quantity": 2, "amount": 300000.00 }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> request) {
        long orderId = idSequence.getAndIncrement();
        String eventId = UUID.randomUUID().toString();

        // Build the order
        Map<String, Object> order = new HashMap<>(request);
        order.put("orderId", orderId);
        order.put("status", "CREATED");
        order.put("createdAt", LocalDateTime.now().toString());
        orders.put(orderId, order);

        // Build the Kafka event as a JSON string
        // In production, use Jackson ObjectMapper or a Schema Registry (Avro)
        String event = String.format(
            "{\"eventId\":\"%s\",\"eventType\":\"ORDER_CREATED\",\"orderId\":%d," +
            "\"customerId\":\"%s\",\"productId\":\"%s\",\"quantity\":%s," +
            "\"amount\":%s,\"timestamp\":\"%s\"}",
            eventId, orderId,
            request.getOrDefault("customerId", "UNKNOWN"),
            request.getOrDefault("productId", "UNKNOWN"),
            request.getOrDefault("quantity", 1),
            request.getOrDefault("amount", 0.0),
            LocalDateTime.now()
        );

        // Publish the event — send() is non-blocking; the CompletableFuture
        // allows us to handle success/failure asynchronously
        CompletableFuture<SendResult<String, String>> future =
            kafkaTemplate.send(ORDER_EVENTS_TOPIC, String.valueOf(orderId), event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Published ORDER_CREATED event: orderId={}, partition={}, offset={}",
                    orderId,
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
            } else {
                log.error("Failed to publish ORDER_CREATED event for orderId={}: {}",
                    orderId, ex.getMessage());
            }
        });

        order.put("eventId", eventId);
        order.put("kafkaTopic", ORDER_EVENTS_TOPIC);
        order.put("message", "Order created and event published to Kafka");

        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    /**
     * GET /api/orders
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders() {
        return ResponseEntity.ok(Map.of("orders", orders.values(), "count", orders.size()));
    }

    /**
     * GET /api/orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Object> getOrder(@PathVariable Long id) {
        Map<String, Object> order = orders.get(id);
        return order != null ? ResponseEntity.ok(order) : ResponseEntity.notFound().build();
    }
}
