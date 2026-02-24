# Advanced Microservices Training — OFSS February 2026

Welcome to the **Advanced Microservices** course materials for Oracle Financial Services Software (OFSS), February 2026.

---

## Course Overview

| Item | Details |
|------|---------|
| **Duration** | 5 Days (40 hours) |
| **Audience** | Java developers with basic Spring Boot experience |
| **Delivery** | Instructor-led, hands-on labs |
| **Tools** | Java 17, Spring Boot 3.2, Docker, Kubernetes, Kafka |

---

## Prerequisites

- Java 17+ installed (`java -version`)
- Maven 3.8+ installed (`mvn -version`)
- Docker Desktop or Docker Engine + Docker Compose
- Git
- An IDE (IntelliJ IDEA recommended, VS Code with Java extensions)
- Basic knowledge of Spring Boot REST APIs
- Basic understanding of HTTP, JSON, and REST principles

---

## Agenda

### Day 1 — Microservices Fundamentals
- Monolith vs Microservices: trade-offs and when to use each
- 12-Factor App principles
- Domain-Driven Design (DDD) basics
- **Lab 01**: Build a simple Product microservice with Spring Boot

### Day 2 — Service Discovery & Communication
- Service registry and discovery (Eureka)
- Synchronous communication (REST, OpenFeign)
- Client-side vs server-side load balancing
- **Lab 02**: Eureka Server + Order Service registration

### Day 3 — API Gateway & Security
- API Gateway pattern (Spring Cloud Gateway)
- Routing, filtering, rate limiting
- JWT-based security at the gateway
- **Lab 03**: Spring Cloud Gateway with routing rules

### Day 4 — Resilience & Observability
- Circuit breaker pattern (Resilience4j)
- Retry, rate limiter, bulkhead patterns
- Distributed tracing (Micrometer + Zipkin)
- Centralized logging (ELK stack overview)
- **Lab 04**: Circuit breaker with Resilience4j

### Day 5 — Event-Driven Architecture & Kubernetes
- Event-driven patterns: Saga, Event Sourcing, CQRS
- Apache Kafka fundamentals
- Deploying microservices to Kubernetes
- **Lab 05**: Event-driven order/notification with Kafka
- **Kubernetes**: Deploy product-service to K8s

---

## Repository Structure

```
Adv_Microservices_ofss_Feb_2026/
├── README.md                        ← You are here
├── slides/
│   ├── 01-microservices-fundamentals.md
│   └── 02-patterns-and-best-practices.md
├── labs/
│   ├── lab01-simple-microservice/   ← Spring Boot CRUD microservice
│   ├── lab02-service-discovery/     ← Eureka Server + service registration
│   ├── lab03-api-gateway/           ← Spring Cloud Gateway
│   ├── lab04-circuit-breaker/       ← Resilience4j circuit breaker
│   └── lab05-event-driven/          ← Kafka producer/consumer
└── kubernetes/
    ├── product-service-deployment.yaml
    ├── product-service-service.yaml
    └── README.md
```

---

## Labs Quick Reference

| Lab | Topic | Port(s) |
|-----|-------|---------|
| [Lab 01](labs/lab01-simple-microservice/README.md) | Simple Spring Boot Microservice | 8081 |
| [Lab 02](labs/lab02-service-discovery/README.md) | Service Discovery with Eureka | 8761, 8082 |
| [Lab 03](labs/lab03-api-gateway/README.md) | API Gateway with Spring Cloud Gateway | 8080 |
| [Lab 04](labs/lab04-circuit-breaker/README.md) | Circuit Breaker with Resilience4j | 8083 |
| [Lab 05](labs/lab05-event-driven/README.md) | Event-Driven with Apache Kafka | 8082, 8085, 9092 |

---

## How to Use This Repository

1. **Clone the repo**
   ```bash
   git clone <repo-url>
   cd Adv_Microservices_ofss_Feb_2026
   ```

2. **Read the slides** in the `slides/` directory for theory before each lab.

3. **Follow each lab's README** for step-by-step instructions.

4. **Build and run** each service:
   ```bash
   cd labs/lab01-simple-microservice
   mvn spring-boot:run
   ```

5. **Docker Compose** labs (Lab 02, 05):
   ```bash
   cd labs/lab02-service-discovery
   docker-compose up --build
   ```

---

## Instructor Contact

For questions during the training, contact your instructor or raise an issue in this repository.

---

*© 2026 OFSS Training Program. All rights reserved.*
