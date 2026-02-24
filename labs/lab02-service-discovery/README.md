# Lab 02 — Service Discovery with Netflix Eureka

## Overview

In this lab you will set up a **Service Registry** using Netflix Eureka and register the **Order Service** as a client. Service discovery eliminates hard-coded URLs between microservices.

By the end of this lab you will understand:
- Why service discovery is necessary in a dynamic microservices environment
- How Netflix Eureka implements the client-side service discovery pattern
- How Eureka clients register, send heartbeats, and de-register
- How to view the Eureka dashboard

---

## The Problem: Hard-Coded URLs Don't Scale

Without service discovery:
```
Order Service → calls → http://product-service-host:8081/api/products
```
This breaks when:
- Services scale to multiple instances (which IP do you call?)
- Containers restart with new IPs
- Services move between hosts

**Solution: Service Registry**

```
1. product-service starts → registers with Eureka ("I am 'product-service', my IP is X.X.X.X:8081")
2. order-service wants product data → asks Eureka "Where is 'product-service'?"
3. Eureka returns the current list of healthy instances
4. order-service calls one of them (load balanced)
```

---

## Architecture

```
┌─────────────────────────────────────────────────┐
│                 Eureka Server                   │
│              (Service Registry)                 │
│                 port: 8761                      │
│                                                 │
│  Registry:                                      │
│  ┌─────────────────────────────────────────┐    │
│  │ order-service  → 172.17.0.3:8082  UP   │    │
│  │ product-service → 172.17.0.4:8081  UP  │    │
│  └─────────────────────────────────────────┘    │
└───────────────┬────────────────────┬────────────┘
                │ register           │ register
                │ heartbeat          │ heartbeat
                ▼                    ▼
     ┌──────────────────┐   ┌──────────────────┐
     │  order-service   │   │  product-service │
     │   port: 8082     │   │   port: 8081     │
     └──────────────────┘   └──────────────────┘
```

---

## Project Structure

```
lab02-service-discovery/
├── docker-compose.yml
├── README.md
├── eureka-server/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/ofss/eurekaserver/
│       │   └── EurekaServerApplication.java
│       └── resources/
│           └── application.yml
└── order-service/
    ├── pom.xml
    └── src/main/
        ├── java/com/ofss/orderservice/
        │   ├── OrderServiceApplication.java
        │   └── controller/OrderController.java
        └── resources/
            └── application.yml
```

---

## Running the Lab

### Option A — Run locally (two terminals)

**Terminal 1 — Start Eureka Server:**
```bash
cd eureka-server
mvn spring-boot:run
```
Wait for: `Started EurekaServerApplication`

**Terminal 2 — Start Order Service:**
```bash
cd order-service
mvn spring-boot:run
```

### Option B — Docker Compose

```bash
# First, build the JARs
cd eureka-server && mvn package -DskipTests && cd ..
cd order-service && mvn package -DskipTests && cd ..

# Start everything
docker-compose up
```

---

## Verifying Service Discovery

1. **Open Eureka Dashboard**: http://localhost:8761
   - You should see `ORDER-SERVICE` listed under "Instances currently registered with Eureka"

2. **Call the Order Service**:
```bash
# Create an order
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"CUST-001","productId":1,"quantity":2}'

# Check instance info
curl http://localhost:8082/api/orders/instance-info
```

3. **Simulate scaling** (run two instances):
```bash
# In a third terminal, start order-service on a different port
cd order-service
SERVER_PORT=8083 mvn spring-boot:run
```
Refresh the Eureka dashboard — you should see two instances of ORDER-SERVICE.

---

## Key Concepts

| Concept | Description |
|---------|-------------|
| **Service Registry** | Central directory of all service instances |
| **Self-Registration** | Services register themselves on startup |
| **Heartbeat** | Periodic signal to confirm service is alive |
| **Self-Preservation** | Eureka keeps registrations even if heartbeats stop (network partition) |
| **Client-Side Discovery** | Client fetches registry and picks an instance |
| **Server-Side Discovery** | Load balancer/gateway fetches registry (used in Lab 03) |

---

## Exercise

1. Start two instances of order-service on ports 8082 and 8083.
2. Watch the Eureka dashboard update.
3. Stop one instance and observe it becoming `DOWN` in the dashboard.
4. Add `product-service` from Lab 01 to this docker-compose.yml.

---

## Key Takeaways

- Service discovery makes microservice communication **dynamic and resilient**.
- Eureka uses **client-side discovery**: each client holds a local copy of the registry.
- The Eureka dashboard provides a real-time view of your service fleet.
