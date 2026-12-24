# Order Service (`order-service`)

A Spring Boot **4.2.1** (Java 21) microservice responsible for managing customer orders, persisting them in **PostgreSQL**, and publishing order lifecycle events to **Apache Kafka** for downstream services (such as `notification-service`).

This service is designed to open and run **independently** in its own IntelliJ IDEA window.

---

## Architecture

```mermaid
flowchart LR
    Client["Client (curl / Postman / PowerShell)"] -->|REST API :8080| OrderService["Order Service\n(oms/order-service)"]
    OrderService -->|JPA / Hibernate| Postgres["PostgreSQL :5432\ndb: order_service"]
    OrderService -->|KafkaTemplate\nAFTER_COMMIT| Kafka["Apache Kafka :9092\ntopic: order-events (3 partitions)"]
    Kafka -->|Consume| Notification["Notification Service\n:8081"]
```

---

## Tech Stack
- **Java 21** & **Spring Boot 4.2.1**
- **Spring Web MVC** (REST API)
- **Spring Data JPA / Hibernate** + **PostgreSQL 16**
- **Jakarta Bean Validation** (`spring-boot-starter-validation`)
- **Spring for Apache Kafka 4** (`spring-boot-starter-kafka`) + Jackson 3 (`JacksonJsonSerializer`)
- **Lombok** & **Maven** (with Maven Wrapper `mvnw` / `mvnw.cmd`)

---

## Package Structure

```text
oms/order-service/
├── pom.xml
├── mvnw / mvnw.cmd
└── src/
    ├── main/
    │   ├── java/order/management/service/
    │   │   ├── ServiceApplication.java
    │   │   ├── config/
    │   │   │   └── KafkaTopicConfig.java                 # Creates order-events & order-events.DLT (3 partitions)
    │   │   ├── controller/
    │   │   │   └── OrderController.java                  # REST endpoints (/api/v1/orders)
    │   │   ├── dto/
    │   │   │   ├── CreateOrderRequest.java               # Validated create payload (record)
    │   │   │   ├── UpdateOrderStatusRequest.java         # Validated status update payload (record)
    │   │   │   ├── OrderResponse.java                    # API response payload (record)
    │   │   │   └── ErrorResponse.java                    # Standard error response JSON
    │   │   ├── entity/
    │   │   │   ├── Order.java                            # JPA entity mapped to table "orders"
    │   │   │   └── OrderStatus.java                      # Enum with state transition rules
    │   │   ├── event/
    │   │   │   ├── OrderEvent.java                       # Kafka event record
    │   │   │   └── OrderEventType.java                   # ORDER_CREATED, ORDER_STATUS_UPDATED, ORDER_CANCELLED
    │   │   ├── exception/
    │   │   │   ├── OrderNotFoundException.java
    │   │   │   ├── InvalidOrderStateException.java
    │   │   │   └── GlobalExceptionHandler.java           # @RestControllerAdvice
    │   │   ├── kafka/
    │   │   │   ├── OrderEventProducer.java               # Publishes events using KafkaTemplate
    │   │   │   └── OrderEventTransactionalListener.java  # Sends to Kafka only AFTER_COMMIT
    │   │   ├── mapper/
    │   │   │   └── OrderMapper.java                      # DTO <-> Entity & server-side total calculation
    │   │   ├── repository/
    │   │   │   └── OrderRepository.java                  # Spring Data JPA repository
    │   │   └── service/
    │   │       ├── OrderService.java
    │   │       └── OrderServiceImpl.java                 # Business logic & transactions
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/order/management/service/
            └── ServiceApplicationTests.java
```

---

## Prerequisites
- **JDK 21** installed
- **Docker Desktop** running (for PostgreSQL, Kafka, and Kafka UI)

---

## 1. Start Infrastructure (Docker Compose)
From the root `ProjectUsingKafka/` folder:

```powershell
cd C:\Users\Samiksha\Documents\ProjectUsingKafka
docker compose up -d
docker compose ps
```

Wait until both `oms-postgres` and `oms-kafka` show **`(healthy)`**:

| Container | Port | Details |
|---|---|---|
| `oms-postgres` | `5432` | DB: `order_service`, User: `postgres`, Password: `kitcoek` |
| `oms-kafka` | `9092` | Apache Kafka 4.0.2 (KRaft mode, no ZooKeeper) |
| `oms-kafka-ui` | `8090` | Web UI at http://localhost:8090 |

---

## 2. Run Order Service

### Option A — IntelliJ IDEA
1. **File → Open** → select `oms/order-service`.
2. Ensure Project SDK is set to **JDK 21**.
3. Reload Maven projects if prompted.
4. Run `ServiceApplication`.

### Option B — PowerShell (Maven Wrapper)
```powershell
cd C:\Users\Samiksha\Documents\ProjectUsingKafka\oms\order-service
.\mvnw.cmd spring-boot:run
```

Service starts on **`http://localhost:8080`**.

---

## Configuration Summary
Key properties in `src/main/resources/application.properties`:

| Property | Value | Purpose |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/order_service` | PostgreSQL database |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto-updates schema for local dev |
| `spring.jpa.open-in-view` | `false` | Disables OSIV |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Host Kafka listener |
| `spring.kafka.producer.value-serializer` | `JacksonJsonSerializer` | Jackson 3 JSON serializer (Spring Kafka 4) |
| `spring.kafka.producer.acks` | `all` | Strong durability |
| `spring.kafka.producer.properties[enable.idempotence]` | `true` | Prevents duplicates on producer retries |
| `spring.kafka.producer.properties[spring.json.add.type.headers]` | `false` | Keeps producer & consumer decoupled |
| `app.kafka.topics.order-events` | `order-events` | Main topic (3 partitions) |
| `app.kafka.topics.order-events-dlt` | `order-events.DLT` | Dead Letter Topic (3 partitions) |

---

## REST API Reference

Base URL: `http://localhost:8080/api/v1/orders`

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/api/v1/orders` | Create a new order & emit `ORDER_CREATED` | `201 Created` |
| `GET` | `/api/v1/orders` | List all orders (optional `?status=CREATED`) | `200 OK` |
| `GET` | `/api/v1/orders/{id}` | Get order by UUID | `200 OK` |
| `PATCH` | `/api/v1/orders/{id}/status` | Update order status & emit `ORDER_STATUS_UPDATED` / `ORDER_CANCELLED` | `200 OK` |
| `DELETE` | `/api/v1/orders/{id}` | Cancel an order (soft cancel) & emit `ORDER_CANCELLED` | `200 OK` |

### Allowed Status Transitions
- `CREATED` → `CONFIRMED`, `CANCELLED`
- `CONFIRMED` → `SHIPPED`, `CANCELLED`
- `SHIPPED` → `DELIVERED`
- `DELIVERED`, `CANCELLED` → terminal states (no further transitions; returns `409 Conflict`)

### PowerShell Examples

```powershell
# 1. Create an order
$order = Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/v1/orders" `
  -ContentType "application/json" `
  -Body '{"customerName":"Rohan Verma","customerEmail":"rohan@example.com","productName":"Wireless Mouse","quantity":2,"unitPrice":799.00}'
$order

# 2. List all orders
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/orders"

# 3. Filter orders by status
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/orders?status=CREATED"

# 4. Get order by ID
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/orders/$($order.id)"

# 5. Update status (CREATED -> CONFIRMED)
Invoke-RestMethod -Method Patch `
  -Uri "http://localhost:8080/api/v1/orders/$($order.id)/status" `
  -ContentType "application/json" `
  -Body '{"status":"CONFIRMED"}'

# 6. Cancel order (CONFIRMED -> CANCELLED)
Invoke-RestMethod -Method Delete -Uri "http://localhost:8080/api/v1/orders/$($order.id)"
```

### curl Examples

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Rohan Verma","customerEmail":"rohan@example.com","productName":"Wireless Mouse","quantity":2,"unitPrice":799.00}'

curl http://localhost:8080/api/v1/orders
```

---

## Kafka Producer Design & Concepts

- **Commit-safe publishing (`@TransactionalEventListener(AFTER_COMMIT)`):** Order Service publishes an internal Spring event inside the DB transaction, and sends to Kafka **only after PostgreSQL commits**. A rolled-back DB transaction never emits a phantom event.
- **Explicit topics (`NewTopic`):** Creates `order-events` and `order-events.DLT` with **3 partitions** on startup (`KAFKA_AUTO_CREATE_TOPICS_ENABLE=false`).
- **Message key = `orderId`:** Ensures all events for the same order route to the **same partition**, preserving chronological order (`ORDER_CREATED` → `ORDER_STATUS_UPDATED` → `ORDER_CANCELLED`).
- **Decoupled JSON:** `spring.json.add.type.headers=false` avoids embedding producer Java class names inside Kafka headers.
- **Idempotent producer:** `acks=all` + `enable.idempotence=true` protect against lost or duplicated messages during network retries.

### Sample `OrderEvent` JSON Payload
```json
{
  "eventId": "e9c1b5f0-8a32-4c2b-9e6d-123456789abc",
  "eventType": "ORDER_CREATED",
  "orderId": "4f8d2a1c-7b65-4e90-a123-abcdef012345",
  "customerName": "Rohan Verma",
  "customerEmail": "rohan@example.com",
  "productName": "Wireless Mouse",
  "quantity": 2,
  "totalAmount": 1598.00,
  "previousStatus": null,
  "currentStatus": "CREATED",
  "occurredAt": "2026-12-24T10:30:00Z"
}
```

---

## Verification Commands

```powershell
# Inspect topic partitions
docker exec -it oms-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic order-events

# Read raw messages from Kafka
docker exec -it oms-kafka /opt/kafka/bin/kafka-console-consumer.sh `
  --bootstrap-server localhost:9092 `
  --topic order-events `
  --from-beginning `
  --property print.key=true `
  --property print.partition=true `
  --property print.offset=true

# Check rows in PostgreSQL
docker exec -it oms-postgres psql -U postgres -d order_service -c "SELECT id, customer_email, total_amount, status FROM orders;"
```

You can also inspect topics, keys, partitions, offsets, and payloads in **Kafka UI** at http://localhost:8090.

---

## Troubleshooting
- **Repeated `AdminMetadataManager: Rebootstrapping` / `Connection refused`:** Kafka is not running. Start Docker Desktop and run `docker compose up -d` from `ProjectUsingKafka/`.
- **Port `5432` already in use:** Stop your local Windows PostgreSQL service or remap the port in `docker-compose.yml` and update `spring.datasource.url`.
- **Port `8080` already in use:** Change `server.port` in `application.properties` or stop the conflicting process.
- **JDK mismatch in IntelliJ:** Set **File → Project Structure → SDK** to **JDK 21**.
