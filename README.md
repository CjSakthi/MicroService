# 🛒 E-Commerce Microservices Platform

A production-grade e-commerce backend built with **Spring Boot 3**, **Spring Cloud**, and **MySQL** following a microservices architecture.

---

## 📐 Architecture Overview

```
                          ┌─────────────────┐
                          │  Service Registry│
                          │  (Eureka :8761)  │
                          └────────┬────────┘
                                   │ Register & Discover
              ┌────────────────────┼────────────────────┐
              ▼                    ▼                    ▼
     ┌─────────────┐      ┌──────────────┐    ┌──────────────┐
     │ API Gateway │      │ User Service │    │Product Service│
     │   :8080     │      │    :8081     │    │    :8082     │
     └──────┬──────┘      └──────────────┘    └──────────────┘
            │  Routes
   ┌────────┼──────────┬──────────┬──────────┐
   ▼        ▼          ▼          ▼          ▼
 User    Product     Cart       Order    Payment
Service  Service    :8083      :8084      :8085
                                    \       /
                                     ▼     ▼
                               Notification :8086
```

## 🧩 Services

| Service              | Port | Description                          |
|----------------------|------|--------------------------------------|
| Service Registry     | 8761 | Eureka Server – service discovery    |
| API Gateway          | 8080 | Spring Cloud Gateway – routing + JWT |
| User Service         | 8081 | Registration, login, JWT auth        |
| Product Service      | 8082 | Products & categories, stock         |
| Cart Service         | 8083 | Shopping cart management             |
| Order Service        | 8084 | Order lifecycle management           |
| Payment Service      | 8085 | Payment processing & refunds         |
| Notification Service | 8086 | Email/SMS/Push notifications         |

---

## 🛠️ Tech Stack

- **Java 17**
- **Spring Boot 3.2**
- **Spring Cloud 2023** (Eureka, Gateway, OpenFeign)
- **MySQL 8**
- **Maven** (multi-module)
- **Lombok**
- **JPA / Hibernate**
- **JWT** (jjwt 0.11.5)

---

## ✅ Prerequisites

| Tool        | Version    |
|-------------|------------|
| Java        | 17+        |
| Maven       | 3.8+       |
| MySQL       | 8.0+       |
| IntelliJ    | 2023+      |
| Git         | any        |

---

## 🚀 Getting Started

### Step 1 – Clone / Open the Project

Open `ecommerce-microservices/` as the **root project** in IntelliJ IDEA.
IntelliJ will detect the multi-module Maven project automatically.

### Step 2 – Set Up MySQL

Start your MySQL server (default: `root / root` on `localhost:3306`).

Run the schema script:

```bash
mysql -u root -p < sql-scripts/schema.sql
```

Or in MySQL Workbench / DBeaver, open and run `sql-scripts/schema.sql`.

> 💡 The `application.yml` files use `createDatabaseIfNotExist=true`, so databases are auto-created on first run even without the script. The script also seeds sample data.

### Step 3 – Configure Passwords

Update the MySQL password in **each** `application.yml` if yours differs from `root`:

```yaml
spring:
  datasource:
    username: root
    password: YOUR_PASSWORD   # ← change this
```

Files to update:
- `user-service/src/main/resources/application.yml`
- `product-service/src/main/resources/application.yml`
- `cart-service/src/main/resources/application.yml`
- `order-service/src/main/resources/application.yml`
- `payment-service/src/main/resources/application.yml`
- `notification-service/src/main/resources/application.yml`

### Step 4 – Build the Project

From the root directory:

```bash
mvn clean install -DskipTests
```

### Step 5 – Start Services (in this exact order)

Open separate terminals for each service:

```bash
# Terminal 1 – Service Registry (start first!)
cd service-registry
mvn spring-boot:run

# Wait for Eureka to start, then:

# Terminal 2 – API Gateway
cd api-gateway
mvn spring-boot:run

# Terminal 3 – User Service
cd user-service
mvn spring-boot:run

# Terminal 4 – Product Service
cd product-service
mvn spring-boot:run

# Terminal 5 – Cart Service
cd cart-service
mvn spring-boot:run

# Terminal 6 – Order Service
cd order-service
mvn spring-boot:run

# Terminal 7 – Payment Service
cd payment-service
mvn spring-boot:run

# Terminal 8 – Notification Service
cd notification-service
mvn spring-boot:run
```

### Step 6 – Verify Everything is Running

Open Eureka Dashboard: **http://localhost:8761**

You should see all 7 services registered:
- `USER-SERVICE`
- `PRODUCT-SERVICE`
- `CART-SERVICE`
- `ORDER-SERVICE`
- `PAYMENT-SERVICE`
- `NOTIFICATION-SERVICE`
- `API-GATEWAY`

---

## 🔌 API Reference (via Gateway: port 8080)

### 🔐 Authentication

#### Register a new user
```http
POST http://localhost:8080/api/v1/auth/register
Content-Type: application/json

{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "password123",
  "phone": "9876543210"
}
```

#### Login
```http
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "password123"
}
```

Response includes a **JWT token**. Use it as:
```
Authorization: Bearer <token>
```

---

### 📦 Products (public – no auth needed)

```http
GET  http://localhost:8080/api/v1/products
GET  http://localhost:8080/api/v1/products/{id}
GET  http://localhost:8080/api/v1/products/search?keyword=iphone
GET  http://localhost:8080/api/v1/categories

POST http://localhost:8080/api/v1/products          # requires auth
PUT  http://localhost:8080/api/v1/products/{id}     # requires auth
DELETE http://localhost:8080/api/v1/products/{id}   # requires auth
```

---

### 🛒 Cart (requires auth)

```http
GET    http://localhost:8080/api/v1/cart/{userId}
POST   http://localhost:8080/api/v1/cart/{userId}/items
       Body: { "productId": 1, "quantity": 2 }
PUT    http://localhost:8080/api/v1/cart/{userId}/items/{productId}?quantity=3
DELETE http://localhost:8080/api/v1/cart/{userId}/items/{productId}
DELETE http://localhost:8080/api/v1/cart/{userId}/clear
```

---

### 📋 Orders (requires auth)

```http
POST http://localhost:8080/api/v1/orders
Body:
{
  "userId": 1,
  "shippingAddress": "123 Main Street, Chennai, India",
  "items": [
    { "productId": 1, "quantity": 1 },
    { "productId": 5, "quantity": 2 }
  ]
}

GET  http://localhost:8080/api/v1/orders/{id}
GET  http://localhost:8080/api/v1/orders/user/{userId}
PATCH http://localhost:8080/api/v1/orders/{id}/status?status=SHIPPED
PATCH http://localhost:8080/api/v1/orders/{id}/cancel
```

---

### 💳 Payments (requires auth)

```http
POST http://localhost:8080/api/v1/payments
Body:
{
  "orderId": 1,
  "userId": 1,
  "amount": 999.99,
  "paymentMethod": "CREDIT_CARD"
}

GET  http://localhost:8080/api/v1/payments/{id}
GET  http://localhost:8080/api/v1/payments/order/{orderId}
GET  http://localhost:8080/api/v1/payments/user/{userId}
POST http://localhost:8080/api/v1/payments/{id}/refund
```

Payment methods: `CREDIT_CARD`, `DEBIT_CARD`, `NET_BANKING`, `UPI`, `WALLET`, `COD`

---

### 🔔 Notifications (requires auth)

```http
POST http://localhost:8080/api/v1/notifications/send
Body:
{
  "userId": 1,
  "email": "john@example.com",
  "subject": "Test",
  "message": "Hello from ecommerce!",
  "type": "EMAIL"
}

GET http://localhost:8080/api/v1/notifications/user/{userId}
```

---

## 🔐 Default Credentials

| User            | Email                  | Password  | Role     |
|-----------------|------------------------|-----------|----------|
| Admin           | admin@ecommerce.com    | admin123  | ADMIN    |

---

## 🗄️ Database Structure

| Service      | Database          |
|--------------|-------------------|
| User         | `user_db`         |
| Product      | `product_db`      |
| Cart         | `cart_db`         |
| Order        | `order_db`        |
| Payment      | `payment_db`      |
| Notification | `notification_db` |

---

## 📧 Email Configuration (Optional)

To enable real email notifications, update `notification-service/application.yml`:

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: your-gmail@gmail.com
    password: your-16-char-app-password   # Gmail App Password
```

> ⚠️ Use a **Gmail App Password**, not your regular Gmail password.
> Go to Google Account → Security → 2-Step Verification → App Passwords.

Without this config, notifications are **logged to console** instead — this is the default behavior and will not cause any errors.

---

## 🧪 Quick Test Flow

1. **Register** a user → get JWT token
2. **Browse products** → GET /api/v1/products
3. **Add to cart** → POST /api/v1/cart/{userId}/items  *(with token)*
4. **Place order** → POST /api/v1/orders  *(with token)*
5. **Pay for order** → POST /api/v1/payments  *(with token)*
6. **Check notifications** → GET /api/v1/notifications/user/{userId}

---

## 📁 Project Structure

```
ecommerce-microservices/
├── pom.xml                          ← Parent POM
├── common-library/                  ← Shared DTOs, exceptions, responses
│   └── src/main/java/com/ecommerce/common/
│       ├── dto/                     ← UserDto, ProductDto, OrderDto, ...
│       ├── exception/               ← GlobalExceptionHandler, custom exceptions
│       └── response/                ← ApiResponse wrapper
├── service-registry/                ← Eureka Server (port 8761)
├── api-gateway/                     ← Spring Cloud Gateway + JWT filter (port 8080)
├── user-service/                    ← Auth + user management (port 8081)
├── product-service/                 ← Products + categories (port 8082)
├── cart-service/                    ← Shopping cart (port 8083)
├── order-service/                   ← Order lifecycle (port 8084)
├── payment-service/                 ← Payment processing (port 8085)
├── notification-service/            ← Email/SMS/Push (port 8086)
└── sql-scripts/
    └── schema.sql                   ← All DDL + seed data
```

---

## ⚙️ JWT Details

- Algorithm: **HS256**
- Expiration: **24 hours**
- Secret (Base64): `bXktc2VjcmV0LWtleS1mb3ItZWNvbW1lcmNlLW1pY3Jvc2VydmljZXMtand0LXRva2Vu`
- The gateway validates tokens and forwards `X-Auth-Username` and `X-Auth-Role` headers to downstream services.

> 🔐 Change the JWT secret in `api-gateway/application.yml` and `user-service/application.yml` before going to production.

---

## 🐛 Troubleshooting

| Problem | Solution |
|---------|----------|
| Services not registering in Eureka | Make sure Eureka starts fully before other services |
| `Communications link failure` | Check MySQL is running and credentials are correct |
| `401 Unauthorized` | Include `Authorization: Bearer <token>` header |
| Feign fallback triggered | Ensure the target service is running and registered in Eureka |
| `Port already in use` | Kill the process using that port or change the port in `application.yml` |

---

## 🚧 Production Considerations

- Replace the JWT secret with a strong random key from an env variable
- Use Spring Cloud Config Server for centralized configuration
- Add distributed tracing (Micrometer + Zipkin)
- Add a message broker (Kafka/RabbitMQ) for async notifications
- Containerize with Docker and orchestrate with Kubernetes
- Add rate limiting in the API Gateway
- Use connection pooling (HikariCP is included by default)
