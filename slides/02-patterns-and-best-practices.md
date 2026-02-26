# Module 02 — Patterns and Best Practices

## Overview

This module covers the essential patterns every microservices engineer must know:

1. Service Discovery
2. API Gateway
3. Circuit Breaker & Resilience
4. Saga Pattern
5. CQRS & Event Sourcing
6. Observability (Logging, Tracing, Metrics)
7. Security

---

## 1. Service Discovery

### Why?

In a dynamic environment (containers, K8s), service IPs change constantly.
Hard-coding IPs in config is fragile and unscalable.

### Client-Side Discovery (Eureka + Spring Cloud LoadBalancer)

```
Service A                  Eureka Registry
   │  1. startup           ┌─────────────────────────┐
   ├──────────────────────►│ service-b: [10.0.0.2:8082│
   │  register             │           10.0.0.3:8082] │
   │                       └─────────────────────────┘
   │  2. want to call B           ▲
   ├──────────────────────────────┤
   │  3. got list of B instances  │
   │◄─────────────────────────────┘
   │  4. pick one (round-robin)
   ├──────────────────────────────► Service B (10.0.0.2:8082)
```

**Implementation:** `@EnableEurekaServer` + `spring-cloud-starter-netflix-eureka-client`

### Server-Side Discovery (Kubernetes)

```
Service A ──► kube-proxy (iptables) ──► Service B Pod 1
                                    └──► Service B Pod 2
```

In Kubernetes, the **Service** object acts as the registry — no Eureka needed!
`kubectl apply -f product-service-service.yaml` creates a stable DNS name.

---

## 2. API Gateway Pattern

### Responsibilities

```
Client
  │
  ▼
┌──────────────────────────────────────────┐
│              API Gateway                 │
│  ┌────────┐ ┌──────────┐ ┌───────────┐  │
│  │Routing │ │Auth/JWT  │ │Rate Limit │  │
│  └────────┘ └──────────┘ └───────────┘  │
│  ┌────────┐ ┌──────────┐ ┌───────────┐  │
│  │ CORS   │ │Load Bal. │ │ Logging   │  │
│  └────────┘ └──────────┘ └───────────┘  │
└───────┬──────────────┬───────────────────┘
        ▼              ▼
  product-service  order-service
```

**Spring Cloud Gateway Route:**
```yaml
routes:
  - id: product-route
    uri: lb://product-service
    predicates:
      - Path=/api/products/**
    filters:
      - AddRequestHeader=X-Gateway, api-gateway
      - name: RequestRateLimiter
        args:
          redis-rate-limiter.replenishRate: 10
          redis-rate-limiter.burstCapacity: 20
```

### Backend for Frontend (BFF) Pattern

When you have different clients (mobile, web, partner API) with different needs,
create a dedicated gateway per client:

```
Mobile App ──► Mobile BFF ──► microservices
Web App    ──► Web BFF    ──► microservices
Partner    ──► Partner API Gateway
```

---

## 3. Resilience Patterns

### Circuit Breaker (Resilience4j)

```
   States:
   ┌──────────────────────────────────────────────────────┐
   │                                                      │
   │  CLOSED ──── (failures > threshold) ────► OPEN      │
   │    │                                        │        │
   │    │◄─── (probes succeed) ─── HALF_OPEN ◄──┘        │
   │                                (wait period)        │
   └──────────────────────────────────────────────────────┘
```

```java
@CircuitBreaker(name = "inventoryService", fallbackMethod = "fallback")
public Inventory checkInventory(String productId) {
    return warehouseClient.getStock(productId); // may fail
}

public Inventory fallback(String productId, Throwable t) {
    return Inventory.unavailable(productId); // safe default
}
```

### Retry Pattern

```java
@Retry(name = "inventoryService")
public Inventory checkInventory(String productId) {
    // Retried up to 3 times with exponential backoff on RuntimeException
}
```

**Configuration:**
```yaml
resilience4j:
  retry:
    instances:
      inventoryService:
        maxAttempts: 3
        waitDuration: 500ms
        enableExponentialBackoff: true
        exponentialBackoffMultiplier: 2
```

### Bulkhead Pattern

Prevents one slow service from consuming all threads:

```java
@Bulkhead(name = "inventoryService", type = Bulkhead.Type.THREADPOOL)
public CompletableFuture<Inventory> checkInventory(String productId) {
    // Runs in a dedicated thread pool; other services unaffected
}
```

### Timeout Pattern

```java
@TimeLimiter(name = "inventoryService")
public CompletableFuture<Inventory> checkInventory(String productId) {
    // Fails fast if response not received within configured timeout
}
```

**Resilience4j Annotation Stack (apply in this order):**
```java
@CircuitBreaker    // 4. wrap in circuit breaker (outermost)
@RateLimiter       // 3. rate limit first
@Bulkhead          // 2. bulkhead around retry
@Retry             // 1. retry innermost
public Response callService(...) { ... }
```

---

## 4. Saga Pattern (Distributed Transactions)

Microservices cannot use ACID transactions across services. Use **Sagas** instead.

### Problem: Multi-Step Business Transaction

```
Place Order:
1. Reserve inventory (inventory-service)
2. Process payment   (payment-service)
3. Create shipment   (shipping-service)

What if step 2 fails? Step 1 must be compensated (unreserve inventory).
```

### Choreography-Based Saga

Each service publishes events; next service reacts:

```
order-service ──► ORDER_CREATED ──► inventory-service
                                          │
                            INVENTORY_RESERVED ──► payment-service
                                                         │
                                         PAYMENT_PROCESSED ──► shipping-service
                                                                      │
                                                          ORDER_FULFILLED
```

If payment fails:
```
payment-service ──► PAYMENT_FAILED ──► inventory-service
                                              (compensate: INVENTORY_RELEASED)
                                       order-service
                                              (ORDER_CANCELLED)
```

### Orchestration-Based Saga

A **Saga Orchestrator** drives the workflow:

```
Saga Orchestrator:
  1. Call inventory-service.reserve()
  2. If success → call payment-service.charge()
  3. If payment fails → call inventory-service.release()  ← compensation
  4. If payment success → call shipping-service.schedule()
```

**Tools:** Apache Camel, Temporal, Axon Framework

---

## 5. CQRS & Event Sourcing

### CQRS (Command Query Responsibility Segregation)

Separate the **write model** (commands) from the **read model** (queries):

```
REST API
  │
  ├── POST/PUT/DELETE ──► Command Handler ──► Write DB (normalized)
  │                                                │
  │                                         Domain Events ──► Read Model Builder
  │                                                                    │
  └── GET ──────────────────────────────────► Read DB (denormalized, optimised)
```

**Why?** Write and read have different requirements:
- Writes: consistency, validation, ACID guarantees
- Reads: performance, flexibility, projections

### Event Sourcing

Store **events** instead of state:

```
Traditional DB:
  accounts table: { id: 1, balance: 5000 }

Event Sourced:
  events table:
    { type: ACCOUNT_OPENED,  amount: 10000, timestamp: t1 }
    { type: WITHDRAWAL,      amount: 3000,  timestamp: t2 }
    { type: DEPOSIT,         amount: 2000,  timestamp: t3 }
    → current balance = 10000 - 3000 + 2000 = 9000 (replay events)
```

**Benefits:**
- Complete audit trail (required for banking/finance)
- Time travel (what was the balance on Jan 1st?)
- Event replay for new read models

---

## 6. Observability — The Three Pillars

### Logging

**Structured logging** (JSON) is essential in microservices:

```java
// Bad: unstructured
log.info("Order " + orderId + " created for customer " + customerId);

// Good: structured (queryable in ELK/Splunk)
log.info("Order created", Map.of(
    "orderId", orderId,
    "customerId", customerId,
    "amount", amount,
    "traceId", MDC.get("traceId")  // correlate across services
));
```

**Correlation IDs:** Pass a `X-Request-ID` header through all service calls so you can trace a single request across 10 services.

### Distributed Tracing (Micrometer + Zipkin)

```
Client → Gateway → Order Service → Inventory Service → DB
           │              │                │
        Span 1         Span 2           Span 3
        └──────────────────────────────────┘
                      Trace ID: abc123
```

**Spring Boot setup:**
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
```

```yaml
management:
  tracing:
    sampling:
      probability: 1.0  # 100% in dev; use 0.1 (10%) in prod
```

### Metrics (Micrometer + Prometheus + Grafana)

```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus
```

Key metrics to monitor:
| Metric | Alert Threshold |
|--------|----------------|
| HTTP request rate | Baseline ± 3σ |
| HTTP error rate (5xx) | > 1% |
| P99 response latency | > 500ms |
| Circuit breaker state | Any OPEN |
| JVM heap usage | > 80% |
| Kafka consumer lag | > 10,000 messages |

---

## 7. Security Best Practices

### JWT-Based Authentication at the Gateway

```
Client ──► API Gateway (validate JWT) ──► microservices (trust gateway)
                  │
            If JWT valid:
            - Extract claims (userId, roles)
            - Forward as headers (X-User-Id, X-User-Roles)
```

Spring Security at the gateway:
```java
@Bean
SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
    return http
        .authorizeExchange(auth -> auth
            .pathMatchers("/api/public/**").permitAll()
            .anyExchange().authenticated()
        )
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
        .build();
}
```

### Service-to-Service Security (mTLS)

In production, use mutual TLS so services can verify each other's identity:
```
order-service ──[client cert]──► inventory-service
              ◄──[server cert]──
              Both verified ✅
```

**In Kubernetes:** Use a service mesh (Istio, Linkerd) to handle mTLS automatically.

### Secrets Management

**Never** store secrets in:
- `application.yml` committed to Git
- Docker images
- Environment variables in `docker-compose.yml`

**Do use:**
- Kubernetes Secrets (with encryption at rest)
- HashiCorp Vault
- AWS Secrets Manager / Azure Key Vault / OCI Vault

---

## 8. Testing Strategy

### The Test Pyramid

```
         ┌─────┐
         │ E2E │  ← Few, slow, expensive (TestContainers + full stack)
        ┌┴─────┴┐
        │Integration│ ← Moderate (@SpringBootTest, @DataJpaTest)
       ┌┴─────────┴┐
       │  Unit Tests │ ← Many, fast, cheap (@ExtendWith(MockitoExtension.class))
       └─────────────┘
```

### Contract Testing (Pact)

When Service A calls Service B, define a **contract**:
- Service A publishes: "I expect this response format from B"
- Service B verifies: "I can fulfil this contract"

Prevents integration failures without running full E2E tests.

```java
// Consumer (Service A) defines the contract
@Pact(consumer = "order-service", provider = "product-service")
RequestResponsePact getProductPact(PactDslWithProvider builder) {
    return builder.given("product 1 exists")
        .uponReceiving("get product 1")
        .path("/api/products/1").method("GET")
        .willRespondWith().status(200)
        .body(new PactDslJsonBody()
            .numberType("id", 1)
            .stringType("name", "Core Banking Suite"))
        .toPact();
}
```

---

## Summary

| Pattern | Problem Solved | Tools |
|---------|---------------|-------|
| Service Discovery | Dynamic service location | Eureka, Kubernetes Service |
| API Gateway | Single entry point, cross-cutting concerns | Spring Cloud Gateway |
| Circuit Breaker | Cascading failure prevention | Resilience4j |
| Retry | Transient failure recovery | Resilience4j |
| Bulkhead | Resource isolation | Resilience4j |
| Saga | Distributed transactions | Kafka events, Axon |
| CQRS | Separate read/write models | Spring + Kafka |
| Event Sourcing | Audit trail, time travel | Axon Framework |
| Distributed Tracing | Cross-service request correlation | Micrometer + Zipkin |
| JWT at Gateway | Centralised authentication | Spring Security |
| mTLS | Service-to-service authentication | Istio, Linkerd |

---

*← Module 01 — Microservices Fundamentals*
