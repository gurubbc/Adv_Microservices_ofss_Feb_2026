# Module 01 — Microservices Fundamentals

## What is a Microservice?

A **microservice** is a small, independently deployable unit of software that:
- Focuses on a **single business capability** (e.g., "manage products", "process payments")
- Is **owned by one team** end-to-end (design → deploy → operate)
- Communicates with other services over **well-defined APIs** (REST, gRPC, events)
- Has its **own data store** (no shared databases)
- Can be **independently scaled, deployed, and failed**

---

## Monolith vs Microservices

### The Monolith

```
┌────────────────────────────────────────────────────────┐
│                   OFSS Banking App                     │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐             │
│  │ Accounts │  │  Loans   │  │Payments  │             │
│  │  Module  │  │  Module  │  │  Module  │             │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘             │
│       │             │             │                    │
│  ┌────▼─────────────▼─────────────▼─────┐             │
│  │         Shared Oracle Database        │             │
│  └───────────────────────────────────────┘             │
└────────────────────────────────────────────────────────┘
       Deploy Everything Together as One WAR/JAR
```

**Pros:**
- Simple to develop initially
- Easy to test end-to-end
- No network latency between components

**Cons as it grows:**
- Long build and deploy cycles (one change → redeploy everything)
- Scaling: must scale the entire app even if only payments is under load
- Technology lock-in: all modules must use the same language/framework
- A bug in one module can crash the entire app
- Large teams stepping on each other's code

---

### Microservices Architecture

```
┌──────────────┐   ┌──────────────┐   ┌──────────────┐
│   Account    │   │    Loan      │   │   Payment    │
│   Service    │   │   Service    │   │   Service    │
│   port:8081  │   │   port:8082  │   │   port:8083  │
│   Oracle DB  │   │  Postgres DB │   │   MySQL DB   │
└──────┬───────┘   └──────┬───────┘   └──────┬───────┘
       │                  │                  │
       └──────────────────┴──────────────────┘
                          │
                   API Gateway (8080)
                          │
                        Client
```

**Pros:**
- Independent deployment (deploy Payment Service without touching Account Service)
- Independent scaling (scale Payment Service 10x during month-end)
- Technology freedom (Java for Accounts, Go for high-performance Payments)
- Fault isolation (Payment Service crash doesn't affect Account Service)
- Smaller, focused teams with full ownership

**Cons:**
- Distributed systems complexity (network failures, latency, consistency)
- Operational overhead (many services to monitor and deploy)
- Data consistency is harder (no ACID transactions across services)
- Requires mature DevOps (CI/CD, containerisation, orchestration)

---

## The 12-Factor App

The [12-Factor App](https://12factor.net/) is a methodology for building cloud-native applications:

| Factor | Principle | Spring Boot Example |
|--------|-----------|---------------------|
| **I. Codebase** | One codebase, tracked in VCS | Git repository per service |
| **II. Dependencies** | Explicitly declare dependencies | `pom.xml` / `build.gradle` |
| **III. Config** | Store config in environment | `application.yml` + env vars |
| **IV. Backing Services** | Treat DBs, queues as attached resources | JDBC URL as env var |
| **V. Build, Release, Run** | Strict separation of stages | Maven build → Docker image → `docker run` |
| **VI. Processes** | Execute as stateless processes | No session state on heap; use Redis |
| **VII. Port Binding** | Export services via port binding | `server.port=8081` |
| **VIII. Concurrency** | Scale out via process model | K8s replicas |
| **IX. Disposability** | Fast startup, graceful shutdown | `spring.lifecycle.timeout-per-shutdown-phase=30s` |
| **X. Dev/Prod Parity** | Keep dev and prod as similar as possible | Docker; same image in all environments |
| **XI. Logs** | Treat logs as event streams | Log to stdout; collect with EFK stack |
| **XII. Admin Processes** | Run admin tasks as one-off processes | Spring Batch jobs |

---

## Domain-Driven Design (DDD) Basics

DDD helps us identify **where to draw the service boundaries**.

### Bounded Contexts

Each microservice should own one **Bounded Context** — a domain where a particular model applies.

```
┌─────────────────────────────────────────────────────────────┐
│                       Banking Domain                        │
│                                                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐  │
│  │   Customer   │  │    Loans     │  │    Payments      │  │
│  │   Context    │  │   Context    │  │    Context       │  │
│  │              │  │              │  │                  │  │
│  │ Customer:    │  │ Customer:    │  │ Customer:        │  │
│  │ - name       │  │ - creditScore│  │ - accountNumber  │  │
│  │ - KYC status │  │ - loanLimit  │  │ - balance        │  │
│  └──────────────┘  └──────────────┘  └──────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

"Customer" means different things in each context — and that's OK!

### Context Mapping Patterns

| Pattern | Description | Use When |
|---------|-------------|---------|
| **Shared Kernel** | Two teams share a subset of the model | Tight coupling acceptable |
| **Customer/Supplier** | Upstream team delivers what downstream needs | Clear dependency direction |
| **Anti-Corruption Layer** | Translator between two models | Integrating legacy systems |
| **Open Host Service** | Publish a formal API for others to consume | Public or shared services |

---

## Service Communication Patterns

### Synchronous (Request-Response)

```
Service A ──── REST/gRPC ────► Service B
         ◄─── response ───────
```

**Use for:** Queries that need an immediate response (e.g., "what is the account balance?")

**Tools:** Spring WebClient, OpenFeign, gRPC

**Concerns:** Tight coupling; Service A blocked while waiting; cascading failures

### Asynchronous (Event-Driven)

```
Service A ──► Kafka/RabbitMQ ──► Service B
              (topic)           (subscriber)
```

**Use for:** Commands that don't need an immediate response (e.g., "send confirmation email")

**Tools:** Spring Kafka, Spring AMQP

**Benefits:** Loose coupling; Service A not blocked; Service B can be down and catch up

---

## Data Management in Microservices

### Database per Service Pattern

**Rule:** Each microservice owns its data exclusively. No service reads another service's DB.

```
✅ CORRECT:
order-service → order-db
product-service → product-db

❌ WRONG:
order-service → order-db
order-service → product-db (direct DB join!)
```

**Why?** Database sharing creates tight coupling — schema changes in product-db break order-service.

### Handling Cross-Service Queries

Instead of DB joins, use:
1. **API Composition**: Call multiple services and join in memory (API Gateway or BFF)
2. **CQRS**: Maintain a read-optimised view (e.g., Elasticsearch) updated via events
3. **Saga Pattern**: Coordinate multi-service transactions via events

---

## Summary

| Topic | Key Takeaway |
|-------|-------------|
| Microservices | Small, single-purpose, independently deployable services |
| When to use | Large teams, complex domains, independent scaling needs |
| When NOT to use | Small teams, simple domains, early-stage products |
| 12-Factor | Guidelines for cloud-native, environment-agnostic services |
| DDD | Use Bounded Contexts to find correct service boundaries |
| Communication | Sync (REST) for queries, Async (Kafka) for events |
| Data | Database-per-service; no shared databases |

---

*Next: Module 02 — Patterns and Best Practices →*
