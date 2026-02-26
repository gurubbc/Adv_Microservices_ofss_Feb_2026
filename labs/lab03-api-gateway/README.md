# Lab 03 — API Gateway with Spring Cloud Gateway

## Overview

In this lab you will set up a **Spring Cloud Gateway** as the single entry point for all client requests. The gateway routes traffic to the correct downstream microservice, applies cross-cutting concerns (headers, retries, CORS), and integrates with Eureka for dynamic service discovery.

By the end of this lab you will understand:
- The API Gateway pattern and its benefits
- How to define routes using predicates and filters in Spring Cloud Gateway
- How the gateway integrates with Eureka for load-balanced routing
- How to inspect and manage routes at runtime via Actuator

---

## Why an API Gateway?

Without a gateway, every client must know all service URLs:
```
Mobile App → http://product-service:8081/api/products
Mobile App → http://order-service:8082/api/orders
Mobile App → http://inventory-service:8083/api/inventory
```

**Problems:** multiple round trips, CORS on every service, auth on every service, no single place to add logging/rate limiting.

**With a Gateway:**
```
Mobile App → http://api-gateway:8080/api/products   → product-service
Mobile App → http://api-gateway:8080/api/orders     → order-service
Mobile App → http://api-gateway:8080/api/inventory  → inventory-service
```

---

## Architecture

```
                         ┌─────────────────┐
              ┌──────────│  Eureka Server  │──────────┐
              │ register │   port: 8761    │ register │
              │          └─────────────────┘          │
              ▼                                       ▼
   ┌──────────────────┐         discover    ┌──────────────────┐
   │   API Gateway    │──────────────────►  │  product-service │
   │   port: 8080     │                     │   port: 8081     │
   │                  │         discover    ├──────────────────┤
   │  Routes:         │──────────────────►  │  order-service   │
   │  /api/products/* │                     │   port: 8082     │
   │  /api/orders/*   │                     └──────────────────┘
   └──────────────────┘
          ▲
          │ all requests
   ┌──────────────┐
   │   Client     │
   │ (curl/app)   │
   └──────────────┘
```

---

## Project Structure

```
lab03-api-gateway/
├── README.md
└── api-gateway/
    ├── pom.xml
    └── src/main/
        ├── java/com/ofss/apigateway/
        │   └── ApiGatewayApplication.java
        └── resources/
            └── application.yml       ← All routing config here
```

---

## Running the Lab

### Prerequisites
Ensure Eureka Server and at least one of product-service or order-service are running (from Labs 01 and 02).

### Start the Gateway

```bash
cd api-gateway
mvn spring-boot:run
```

Gateway starts on **http://localhost:8080**

---

## Testing the Gateway

```bash
# ── Via Gateway (port 8080) — routes to product-service (port 8081) ──
curl http://localhost:8080/api/products

# ── Via Gateway — routes to order-service (port 8082) ──
curl http://localhost:8080/api/orders

# ── Inspect all configured routes at runtime ──
curl http://localhost:8080/actuator/gateway/routes | python3 -m json.tool

# ── Health check ──
curl http://localhost:8080/actuator/health
```

Check the response headers — you should see:
```
X-Served-By: api-gateway
```

---

## Key Gateway Concepts

### Predicates (Route Matching)
| Predicate | Example | Description |
|-----------|---------|-------------|
| `Path` | `Path=/api/products/**` | Match URL path |
| `Method` | `Method=GET,POST` | Match HTTP method |
| `Header` | `Header=X-Request-Id, \d+` | Match a header value |
| `Host` | `Host=**.ofss.com` | Match host header |

### Filters (Request/Response Transformation)
| Filter | Description |
|--------|-------------|
| `AddRequestHeader` | Add a header before forwarding |
| `AddResponseHeader` | Add a header in the response |
| `StripPrefix` | Remove path prefix before forwarding |
| `Retry` | Retry failed requests |
| `CircuitBreaker` | Wrap route in a circuit breaker |
| `RequestRateLimiter` | Rate limit using Redis |

---

## Exercise

1. Add a `StripPrefix=1` filter to the product-service route and change the path predicate to `/products/**`. Verify you can access `http://localhost:8080/products` and it routes correctly.
2. Add a `CircuitBreaker` filter to the order-service route with a fallback URI.
3. Add a `RequestRateLimiter` filter (requires Redis) and observe rate limiting in action.

---

## Key Takeaways

- The API Gateway is the **front door** for all microservice traffic.
- Routes are defined as **predicate + filter chains** — no code changes needed for routing.
- `lb://` prefix enables **Eureka-integrated load balancing** transparently.
- The `/actuator/gateway/routes` endpoint lets you inspect routing at runtime.
