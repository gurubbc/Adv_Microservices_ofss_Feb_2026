# Lab 04 — Circuit Breaker with Resilience4j

## Overview

In this lab you will implement the **Circuit Breaker pattern** using Resilience4j in the **Inventory Service**. The circuit breaker prevents cascading failures when a downstream service (the "warehouse service") becomes unavailable.

By the end of this lab you will understand:
- Why cascading failures are a critical microservices problem
- The three states of a circuit breaker (CLOSED, OPEN, HALF_OPEN)
- How to use Resilience4j's `@CircuitBreaker` and `@Retry` annotations
- How to write fallback methods for graceful degradation
- How to monitor circuit breaker state via Spring Boot Actuator

---

## The Problem: Cascading Failures

```
Client → Inventory Service → Warehouse Service (DOWN)
                    ↑
         Threads pile up waiting
         for timeout (30s default)
                    ↓
         Inventory Service runs out of threads
                    ↓
         Inventory Service also becomes unresponsive
                    ↓
         Everything downstream fails too (cascade)
```

**Solution: Circuit Breaker**
```
Client → Inventory Service → Circuit Breaker
                                   │
                    CLOSED ────────┼──→ Warehouse Service (DOWN)
                    (fails 5x)     │           ↑ Fails
                                   │
                    OPEN ──────────┼──→ Fallback response (immediate)
                    (10 seconds)   │    No thread blocking!
                                   │
                    HALF_OPEN ─────┼──→ Warehouse Service (probe)
                    (probe 3 calls)│    ↑ Success? → CLOSED
                                         Fail? → OPEN again
```

---

## Circuit Breaker States

```
         failure rate > 50%
CLOSED ─────────────────────► OPEN
  ▲                              │
  │ success rate OK              │ wait 10 seconds
  │                              ▼
HALF_OPEN ◄───────────────── OPEN
  │   3 probe calls allowed
  └──► if > 50% fail → OPEN again
```

| State | Behavior |
|-------|---------|
| **CLOSED** | Normal operation. Failures are tracked. |
| **OPEN** | All calls are short-circuited to fallback. No calls to downstream. |
| **HALF_OPEN** | Limited probe calls allowed. Decides whether to CLOSE or re-OPEN. |

---

## Project Structure

```
lab04-circuit-breaker/
├── README.md
└── inventory-service/
    ├── pom.xml
    ├── Dockerfile
    └── src/main/
        ├── java/com/ofss/inventoryservice/
        │   ├── InventoryServiceApplication.java
        │   └── controller/
        │       └── InventoryController.java   ← Circuit breaker here
        └── resources/
            └── application.yml               ← Resilience4j config
```

---

## Running the Lab

```bash
cd inventory-service
mvn spring-boot:run
```

Service starts on **http://localhost:8083**

---

## Demo: Tripping the Circuit Breaker

Follow these steps to see the circuit breaker in action:

### Step 1: Normal operation (CLOSED state)
```bash
# Check inventory — succeeds
curl http://localhost:8083/api/inventory/PROD-001
# {"productId":"PROD-001","quantity":150,"status":"IN_STOCK",...}
```

### Step 2: Enable failure simulation
```bash
curl -X POST "http://localhost:8083/api/inventory/simulate-failure?enabled=true"
```

### Step 3: Send 6+ failing requests to trip the circuit
```bash
for i in {1..6}; do
  curl http://localhost:8083/api/inventory/PROD-001
  echo ""
done
# After ~5 failures: circuit opens, fallback is returned
```

### Step 4: Observe the circuit is OPEN
```bash
# Check circuit breaker state via Actuator
curl http://localhost:8083/actuator/health | python3 -m json.tool
# Look for: "inventoryService": {"status": "CIRCUIT_OPEN"}
```

### Step 5: Restore the service
```bash
curl -X POST "http://localhost:8083/api/inventory/simulate-failure?enabled=false"
# Wait 10 seconds for waitDurationInOpenState
# Then send a request — circuit will move to HALF_OPEN, then CLOSED
curl http://localhost:8083/api/inventory/PROD-001
```

---

## Monitoring Circuit Breaker State

```bash
# Circuit breaker health
curl http://localhost:8083/actuator/health

# All metrics
curl http://localhost:8083/actuator/metrics/resilience4j.circuitbreaker.state

# Prometheus-format metrics (for Grafana dashboards)
curl http://localhost:8083/actuator/prometheus | grep resilience4j
```

---

## Resilience4j Configuration Reference

Key settings in `application.yml`:

| Property | Value | Meaning |
|---------|-------|---------|
| `slidingWindowSize` | 10 | Track last 10 calls |
| `failureRateThreshold` | 50 | Open if ≥50% fail |
| `minimumNumberOfCalls` | 5 | Need at least 5 calls before evaluating |
| `waitDurationInOpenState` | 10s | Stay OPEN for 10 seconds |
| `permittedNumberOfCallsInHalfOpenState` | 3 | Allow 3 probes in HALF_OPEN |

---

## Other Resilience4j Patterns

| Annotation | Purpose |
|-----------|---------|
| `@CircuitBreaker` | Fail fast when a service is down |
| `@Retry` | Retry transient failures with backoff |
| `@RateLimiter` | Limit calls per time window |
| `@Bulkhead` | Limit concurrent calls (thread pool or semaphore) |
| `@TimeLimiter` | Enforce call timeout |

---

## Exercise

1. Add a `@RateLimiter` to limit `/api/inventory/{productId}` to 10 requests per second.
2. Add a `@TimeLimiter` with a 2-second timeout.
3. Create a separate circuit breaker instance with different thresholds for a `/api/inventory/bulk` endpoint.

---

## Key Takeaways

- The circuit breaker **prevents cascading failures** by failing fast.
- **Fallback methods** provide graceful degradation (cached or default data).
- The circuit is **self-healing**: it automatically probes for recovery.
- **Actuator integration** gives you real-time visibility into circuit breaker state.
