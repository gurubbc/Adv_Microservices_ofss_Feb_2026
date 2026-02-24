package com.ofss.orderservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * OrderController demonstrates a service registered with Eureka.
 *
 * The @Value annotation reads the service instance info from
 * application.yml so we can display it in responses — useful
 * to confirm which instance is handling a request when running
 * multiple instances behind a load balancer.
 */
@RestController
@RequestMapping("/api/orders")
@Slf4j
public class OrderController {

    /** Injected from application.yml — identifies this instance */
    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${server.port}")
    private String port;

    private final Map<Long, Map<String, Object>> orderStore = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(1);

    /**
     * GET /api/orders
     * Returns all orders, along with which service instance served the request.
     * When you scale to multiple instances, you'll see the port change.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders() {
        log.info("getAllOrders called on instance running on port {}", port);
        return ResponseEntity.ok(Map.of(
                "servedBy", serviceName + ":" + port,
                "orders", new ArrayList<>(orderStore.values())
        ));
    }

    /**
     * GET /api/orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Object> getOrderById(@PathVariable Long id) {
        Map<String, Object> order = orderStore.get(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }

    /**
     * POST /api/orders
     * Creates a new order.
     *
     * Request body example:
     * { "customerId": "CUST-001", "productId": 1, "quantity": 2 }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> orderRequest) {
        long id = idSequence.getAndIncrement();
        Map<String, Object> order = new ConcurrentHashMap<>(orderRequest);
        order.put("id", id);
        order.put("status", "PENDING");
        order.put("createdAt", LocalDateTime.now().toString());
        order.put("servedBy", serviceName + ":" + port);
        orderStore.put(id, order);

        log.info("Order {} created on instance port {}", id, port);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    /**
     * GET /api/orders/instance-info
     * Shows which Eureka instance is handling the request.
     * Useful for demonstrating load balancing across multiple instances.
     */
    @GetMapping("/instance-info")
    public ResponseEntity<Map<String, String>> instanceInfo() {
        return ResponseEntity.ok(Map.of(
                "service", serviceName,
                "port", port,
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
