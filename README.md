# 📬 Notification Service

A production-ready **multi-channel notification service** built with Spring Boot 3, Hibernate / JPA, and H2 (swappable to any RDBMS).

---

## 🏗️ Architecture

```
notification-service/
├── channel/                   # Strategy pattern — one sender per channel
│   ├── NotificationSender.java         (interface)
│   ├── EmailNotificationSender.java    (EMAIL)
│   ├── SmsNotificationSender.java      (SMS)
│   └── PushNotificationSender.java     (PUSH)
├── config/
│   ├── DataInitializer.java    # Seeds sample data on startup
│   └── OpenApiConfig.java      # Swagger / OpenAPI 3 metadata
├── controller/
│   └── NotificationController.java     # REST endpoints
├── dto/
│   ├── ApiResponse.java        # Generic response envelope
│   ├── NotificationRequest.java
│   ├── NotificationResponse.java
│   └── NotificationStats.java
├── entity/
│   ├── NotificationRecord.java # Hibernate entity
│   ├── NotificationChannel.java (EMAIL | SMS | PUSH)
│   └── NotificationStatus.java  (PENDING | SENT | FAILED | RETRYING)
├── exception/
│   ├── NotificationNotFoundException.java
│   └── GlobalExceptionHandler.java
├── repository/
│   └── NotificationRepository.java     # JPA repository + custom queries
└── service/
    ├── NotificationService.java         (interface)
    └── impl/NotificationServiceImpl.java
```

### Design Patterns Used
| Pattern | Where |
|---------|-------|
| **Strategy** | `NotificationSender` interface + 3 concrete channels |
| **Repository** | Spring Data JPA with custom JPQL queries |
| **Builder** | All DTOs and entities use Lombok `@Builder` |
| **Factory / DI** | Senders injected as a `List<NotificationSender>` and keyed by channel |

---

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+

### Run the application
```bash
cd notification-service
mvn spring-boot:run
```

The service starts on **http://localhost:8080**.

### Interactive API docs
Open **http://localhost:8080/swagger-ui.html**

### H2 Console (dev DB browser)
Open **http://localhost:8080/h2-console**
- JDBC URL: `jdbc:h2:mem:notificationdb`
- Username: `sa` | Password: *(blank)*

---

## 📡 REST Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/notifications/send` | Send a notification |
| `GET`  | `/api/v1/notifications/history` | Paginated history |
| `GET`  | `/api/v1/notifications/{id}` | Single record by ID |
| `GET`  | `/api/v1/notifications/recipient/{recipient}` | By recipient |
| `GET`  | `/api/v1/notifications/channel/{channel}` | Filter by channel |
| `GET`  | `/api/v1/notifications/status/{status}` | Filter by status |
| `GET`  | `/api/v1/notifications/search?query=` | Keyword search |
| `POST` | `/api/v1/notifications/{id}/retry` | Retry failed notification |
| `GET`  | `/api/v1/notifications/stats` | Aggregated statistics |

### Sample Requests

**Send an Email**
```bash
curl -X POST http://localhost:8080/api/v1/notifications/send \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "alice@example.com",
    "subject": "Welcome!",
    "message": "Thank you for joining our platform.",
    "channel": "EMAIL"
  }'
```

**Send an SMS**
```bash
curl -X POST http://localhost:8080/api/v1/notifications/send \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "+919876543210",
    "subject": "OTP",
    "message": "Your verification code is 847291.",
    "channel": "SMS"
  }'
```

**Get History (page 0, size 5)**
```bash
curl "http://localhost:8080/api/v1/notifications/history?page=0&size=5"
```

**Retry a Failed Notification**
```bash
curl -X POST http://localhost:8080/api/v1/notifications/3/retry
```

**Get Stats**
```bash
curl http://localhost:8080/api/v1/notifications/stats
```

---

## ⚙️ Configuration

All settings live in `src/main/resources/application.properties`.

### Channel Selection
```properties
# Default channel when request omits the "channel" field
notification.default-channel=EMAIL     # EMAIL | SMS | PUSH
notification.retry-attempts=3
```

### Mock vs Real Delivery
```properties
# Set to false and configure SMTP for real email delivery
notification.email.mock=true
notification.sms.mock=true
notification.push.mock=true
```

### Real Email (SMTP)
```properties
notification.email.mock=false
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=you@gmail.com
spring.mail.password=app-password
```

### Production Database (PostgreSQL example)
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/notifications
spring.datasource.username=postgres
spring.datasource.password=secret
spring.jpa.hibernate.ddl-auto=update
```

---

## 🧪 Running Tests

```bash
# Unit tests
mvn test -Dtest=NotificationServiceImplTest

# Integration tests
mvn test -Dtest=NotificationControllerIntegrationTest

# All tests
mvn test
```

---

## 📊 Database Schema

```sql
CREATE TABLE notification_records (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient      VARCHAR(255)  NOT NULL,
    subject        VARCHAR(500)  NOT NULL,
    message        TEXT          NOT NULL,
    channel        VARCHAR(20)   NOT NULL,   -- EMAIL | SMS | PUSH
    status         VARCHAR(20)   NOT NULL,   -- PENDING | SENT | FAILED | RETRYING
    error_message  VARCHAR(1000),
    attempt_count  INT           NOT NULL DEFAULT 0,
    created_at     TIMESTAMP     NOT NULL,
    updated_at     TIMESTAMP,
    last_attempt_at TIMESTAMP
);
```

---

## 🔌 Adding a New Channel

1. Add the enum value to `NotificationChannel.java`
2. Create `YourChannelNotificationSender implements NotificationSender`
3. Annotate it with `@Component` — Spring auto-registers it
4. Add configuration properties as needed

No changes to the service or controller are required.

---

## 📦 Build

```bash
mvn clean package -DskipTests
java -jar target/notification-service-1.0.0.jar
```
