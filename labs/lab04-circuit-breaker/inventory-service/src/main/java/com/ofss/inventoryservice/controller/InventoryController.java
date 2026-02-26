package com.ofss.inventoryservice.controller;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * InventoryController demonstrates Resilience4j patterns.
 *
 * The controller simulates calling an external "warehouse" service.
 * Toggle the failure mode via POST /api/inventory/simulate-failure
 * to see the circuit breaker trip.
 *
 * Circuit Breaker States:
 *   CLOSED    → Normal operation. Failures are counted.
 *   OPEN      → Requests are short-circuited (fallback called immediately).
 *   HALF_OPEN → A probe request is allowed to test if the service recovered.
 */
@RestController
@RequestMapping("/api/inventory")
@Slf4j
public class InventoryController {

    // Simulated failure flag — toggle via API to demonstrate circuit breaking
    private boolean simulateFailure = false;

    // Tracks how many times the fallback was invoked
    private final AtomicInteger fallbackCount = new AtomicInteger(0);

    @Value("${warehouse.service.url:http://localhost:9999}")
    private String warehouseServiceUrl;

    /**
     * GET /api/inventory/{productId}
     *
     * Checks inventory for a product by calling the "warehouse service".
     *
     * @CircuitBreaker wraps this method. If it throws an exception:
     *   - The failure is counted toward the threshold
     *   - If the threshold is reached, the circuit OPENS
     *   - Subsequent calls go directly to inventoryFallback() without executing this method
     *
     * @Retry retries the call up to 3 times before counting it as a failure.
     */
    @GetMapping("/{productId}")
    @CircuitBreaker(name = "inventoryService", fallbackMethod = "inventoryFallback")
    @Retry(name = "inventoryService")
    public ResponseEntity<Map<String, Object>> checkInventory(@PathVariable String productId) {
        log.info("Checking inventory for product: {}", productId);

        if (simulateFailure) {
            // Simulate the external warehouse service being unavailable
            log.warn("Simulated failure active — throwing exception for product {}", productId);
            throw new RuntimeException("Warehouse service is unavailable (simulated)");
        }

        // In a real service, this would call: restTemplate.getForObject(warehouseServiceUrl + "/stock/" + productId, ...)
        // For this demo, we return mock data
        Map<String, Object> inventory = Map.of(
                "productId", productId,
                "quantity", 150,
                "warehouse", "MUMBAI-01",
                "status", "IN_STOCK",
                "circuitBreakerState", "CLOSED"
        );

        return ResponseEntity.ok(inventory);
    }

    /**
     * Fallback method — called when the circuit is OPEN or a call fails.
     *
     * IMPORTANT: The fallback method must have the same signature as the
     * protected method, plus an additional Throwable parameter.
     *
     * This returns cached/default data so the client still gets a response.
     */
    public ResponseEntity<Map<String, Object>> inventoryFallback(
            String productId, Throwable throwable) {

        int count = fallbackCount.incrementAndGet();
        log.warn("Circuit breaker fallback invoked for product {} (call #{}) — Reason: {}",
                productId, count, throwable.getMessage());

        // Return a degraded but still useful response
        Map<String, Object> fallbackResponse = Map.of(
                "productId", productId,
                "quantity", -1,          // -1 indicates data is stale/unavailable
                "warehouse", "UNKNOWN",
                "status", "SERVICE_UNAVAILABLE",
                "circuitBreakerState", "OPEN",
                "message", "Inventory service temporarily unavailable. Please try again later.",
                "fallbackInvocations", count
        );

        return ResponseEntity.ok(fallbackResponse);
    }

    /**
     * POST /api/inventory/simulate-failure?enabled=true
     * Toggle simulated failure to demonstrate the circuit breaker tripping.
     */
    @PostMapping("/simulate-failure")
    public ResponseEntity<Map<String, Object>> toggleFailure(
            @RequestParam(defaultValue = "true") boolean enabled) {

        this.simulateFailure = enabled;
        log.info("Simulated failure mode set to: {}", enabled);
        return ResponseEntity.ok(Map.of(
                "simulateFailure", enabled,
                "message", enabled
                        ? "Failure simulation ON — subsequent inventory calls will fail"
                        : "Failure simulation OFF — inventory calls will succeed"
        ));
    }

    /**
     * GET /api/inventory/status
     * Returns the current simulation status and fallback count.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "simulateFailure", simulateFailure,
                "fallbackInvocations", fallbackCount.get(),
                "hint", "POST /api/inventory/simulate-failure?enabled=true to trip the circuit"
        ));
    }
}
