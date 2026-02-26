package com.ofss.orderservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Order Service (Kafka Producer) — Lab 05.
 *
 * This service publishes OrderCreatedEvent messages to the Kafka topic
 * "order-events" whenever a new order is created via the REST API.
 *
 * Event flow:
 *   POST /api/orders → OrderController → KafkaTemplate.send("order-events", event)
 *                                                ↓
 *                                        Kafka Broker (topic: order-events)
 *                                                ↓
 *                                        notification-service (consumer)
 */
@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
