# Lab 05 — Event-Driven Architecture with Apache Kafka

## Overview

In this lab you will implement **event-driven communication** between two microservices using **Apache Kafka**. The Order Service publishes events when orders are created; the Notification Service consumes those events and sends confirmations — without either service knowing about the other.

By the end of this lab you will understand:
- Why event-driven architecture solves coupling problems in microservices
- Core Kafka concepts: topics, partitions, consumer groups, offsets
- How to use Spring Kafka's `KafkaTemplate` to publish events
- How to use `@KafkaListener` to consume events
- How consumer groups enable scalable, parallel processing

---

## The Problem: Synchronous Coupling

With direct REST calls:
```
POST /orders → order-service → POST /notifications → notification-service
                                         ↑
                    What if notification-service is down?
                    order-service fails too!
                    What if we add SMS, push, audit logging?
                    order-service must call all of them!
```

**With Kafka:**
```
POST /orders → order-service → Kafka topic "order-events"
                                       │
                    ┌──────────────────┼──────────────────┐
                    ▼                  ▼                  ▼
            notification-        audit-service      analytics-service
               service           (consumes)          (consumes)
             (consumes)
```

- order-service doesn't know (or care) who consumes its events
- notification-service can be down and catch up when it comes back
- New consumers can be added without changing order-service

---

## Kafka Core Concepts

```
Producer                    Broker (Kafka)                    Consumer
   │                                                              │
   │      Topic: "order-events" (3 partitions)                   │
   │    ┌────────────────────────────────────────┐               │
   │    │ Partition 0: [msg0] [msg3] [msg6]...   │◄──────────────┤
   └───►│ Partition 1: [msg1] [msg4] [msg7]...   │◄──────────────┤ Consumer
        │ Partition 2: [msg2] [msg5] [msg8]...   │◄──────────────┘  Group
        └────────────────────────────────────────┘
```

| Concept | Description |
|---------|-------------|
| **Topic** | Named stream of records (like a database table) |
| **Partition** | Topic subdivision; enables parallel processing |
| **Offset** | Position of a message within a partition |
| **Consumer Group** | Set of consumers that share partition assignments |
| **Producer** | Writes records to a topic |
| **Consumer** | Reads records from a topic |

---

## Architecture

```
┌──────────────────┐    publish     ┌──────────────┐    consume    ┌──────────────────────┐
│  order-service   │───────────────►│  Kafka Topic │──────────────►│ notification-service │
│  port: 8085      │  order-events  │ "order-events│               │  port: 8086          │
│                  │                │  (3 parts.)  │               │                      │
│ POST /api/orders │                └──────────────┘               │ @KafkaListener       │
│    publishes     │                                               │ sends notification   │
│    JSON event    │                                               └──────────────────────┘
└──────────────────┘
        ▲
        │ HTTP
   Client / curl
```

---

## Running the Lab

### Step 1: Start Kafka with Docker Compose

```bash
cd labs/lab05-event-driven

# Start Zookeeper and Kafka (without the Spring Boot services)
docker-compose up zookeeper kafka kafka-ui -d

# Wait ~30 seconds for Kafka to be ready
docker-compose logs -f kafka
# Look for: "started (kafka.server.KafkaServer)"
```

### Step 2: Start the Spring Boot services

**Terminal 1 — Order Service:**
```bash
cd order-service
mvn spring-boot:run
# Starts on port 8085
```

**Terminal 2 — Notification Service:**
```bash
cd notification-service
mvn spring-boot:run
# Starts on port 8086
```

### OR use Docker Compose for everything:
```bash
# Build JARs first
cd order-service && mvn package -DskipTests && cd ..
cd notification-service && mvn package -DskipTests && cd ..

# Start everything
docker-compose up
```

---

## Demo

### Publish an event

```bash
# Create an order — this publishes an event to Kafka
curl -X POST http://localhost:8085/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-OFSS-001",
    "productId": "PROD-CBS-001",
    "quantity": 1,
    "amount": 250000.00
  }'
```

### Watch the notification-service logs

You should see:
```
╔══════════════════════════════════════════════════════╗
║ Received event from Kafka                            ║
║  Topic: order-events  Partition: 0  Offset: 0
║  Payload: {"eventId":"...","eventType":"ORDER_CREATED",...}
╚══════════════════════════════════════════════════════╝
📧 Sending ORDER CONFIRMATION notification:
   To: CUST-OFSS-001 (Customer ID)
   Subject: Order #1 Confirmed
   ✅ Notification sent successfully
```

### Verify notifications were processed

```bash
curl http://localhost:8086/api/notifications
```

### Browse Kafka topics in the UI

Open **http://localhost:8090** to see the Kafka UI:
- View the `order-events` topic and messages
- View consumer group `notification-group` and offsets

---

## Key Spring Kafka API

### Producer
```java
// Inject KafkaTemplate
@Autowired
KafkaTemplate<String, String> kafkaTemplate;

// Publish a message
kafkaTemplate.send("topic-name", "message-key", "message-value");
```

### Consumer
```java
@KafkaListener(topics = "topic-name", groupId = "my-group")
public void listen(String message) {
    // Process the message
}
```

---

## Exercise

1. Create a second consumer: `audit-service` that also reads from `order-events` with a different `groupId = "audit-group"`. Verify it receives all events independently.
2. Add a `CANCELLED` event type: create a `DELETE /api/orders/{id}` endpoint that publishes an `ORDER_CANCELLED` event.
3. Explore the Kafka UI (http://localhost:8090): examine partitions, offsets, and consumer lag.

---

## Key Takeaways

- Kafka **decouples** producers from consumers — they never call each other directly.
- **Consumer groups** allow multiple instances to share the processing load.
- **Offsets** let consumers restart and replay messages.
- **At-least-once delivery** is the default; use idempotent consumers to handle duplicates.
