package com.ofss.inventoryservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Inventory Service — demonstrates Resilience4j circuit breaker patterns.
 *
 * This service simulates calling an external "warehouse" service.
 * When the warehouse service is down, the circuit breaker:
 *  1. Detects failures (CLOSED → OPEN after failure threshold)
 *  2. Short-circuits requests (OPEN state — returns fallback immediately)
 *  3. Probes for recovery (OPEN → HALF_OPEN → CLOSED)
 */
@SpringBootApplication
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }
}
