# Lab 01 — Simple Spring Boot Microservice

## Overview

In this lab you will build a **Product Service** — a standalone Spring Boot microservice that exposes a RESTful CRUD API for managing financial software products.

By the end of this lab you will understand:
- How to structure a Spring Boot microservice (Controller → Service → Model)
- How to expose REST endpoints and handle HTTP status codes correctly
- How to use Spring Boot Actuator for health and metrics
- How to containerise the service with Docker (multi-stage build)

---

## Project Structure

```
lab01-simple-microservice/
├── pom.xml
├── Dockerfile
├── src/main/java/com/ofss/productservice/
│   ├── ProductServiceApplication.java   ← Spring Boot entry point
│   ├── controller/
│   │   └── ProductController.java       ← REST API layer
│   ├── model/
│   │   └── Product.java                 ← Domain model
│   └── service/
│       └── ProductService.java          ← Business/data layer
└── src/main/resources/
    └── application.yml                  ← Configuration
```

---

## Key Concepts

### Layered Architecture
```
HTTP Request
     ↓
ProductController  (REST layer — handles HTTP)
     ↓
ProductService     (Business layer — handles logic)
     ↓
ConcurrentHashMap  (Data layer — would be a DB in production)
```

### Spring Boot Annotations Used
| Annotation | Purpose |
|-----------|---------|
| `@SpringBootApplication` | Enables auto-configuration, component scan |
| `@RestController` | Marks class as REST controller; returns JSON by default |
| `@RequestMapping` | Maps base URL path |
| `@GetMapping / @PostMapping / …` | Maps HTTP verbs to methods |
| `@PathVariable` | Extracts `{id}` from the URL path |
| `@RequestBody` | Deserialises JSON request body to a Java object |
| `@Service` | Marks class as a Spring-managed service bean |
| `@Data / @Builder` | Lombok — generates boilerplate code |

---

## Running the Service

### Option A — Maven (local)

```bash
# From the lab01-simple-microservice directory
mvn spring-boot:run
```

Service starts on **http://localhost:8081**

### Option B — Docker

```bash
# Build the image
docker build -t product-service:1.0.0 .

# Run the container
docker run -p 8081:8081 product-service:1.0.0
```

---

## API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | List all products |
| GET | `/api/products/{id}` | Get product by ID |
| POST | `/api/products` | Create new product |
| PUT | `/api/products/{id}` | Update existing product |
| DELETE | `/api/products/{id}` | Delete product |
| GET | `/actuator/health` | Service health check |
| GET | `/actuator/info` | Application info |

### Sample Requests

```bash
# List all products
curl http://localhost:8081/api/products

# Get product with ID 1
curl http://localhost:8081/api/products/1

# Create a new product
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Payment Hub","description":"Unified payment processing","price":150000.00}'

# Update product with ID 1
curl -X PUT http://localhost:8081/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Core Banking Suite v2","description":"Updated description","price":280000.00}'

# Delete product with ID 2
curl -X DELETE http://localhost:8081/api/products/2

# Health check
curl http://localhost:8081/actuator/health
```

---

## Exercise

1. Add a `category` field to the `Product` model (e.g., "Banking", "Payments", "Risk").
2. Add a `GET /api/products/search?name=...` endpoint to search products by name.
3. Add input validation using `spring-boot-starter-validation` and `@NotBlank`, `@Positive`.

---

## Key Takeaways

- A microservice is a **small, independently deployable unit** focused on one domain.
- The **layered architecture** (Controller → Service → Repository) keeps concerns separated.
- **Actuator** provides production-ready health checks and metrics out of the box.
- **Multi-stage Docker builds** keep the final image small and secure.
