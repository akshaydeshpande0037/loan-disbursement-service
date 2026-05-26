# 🏦 Loan Disbursement Service

> A production-ready Spring Boot microservice implementing automated loan lifecycle management — from eligibility checks through fund disbursement — with JWT security, RabbitMQ event pipeline, and full audit logging.

[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-orange?logo=rabbitmq)](https://www.rabbitmq.com/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql)](https://www.mysql.com/)

---

## 📌 Project Context

- **End-to-end loan lifecycle** — apply → eligibility → document verification → approval → disbursement
- **Event-driven architecture** with RabbitMQ for decoupled pipeline stages
- **RBAC security** with JWT (Applicant / Loan Officer / Admin roles)
- **Regulatory compliance** — KYC audit logging, FOIR & CIBIL-based eligibility
- **Clean architecture** following SOLID principles and Layered Architecture

---

## 🏗️ Architecture

```
┌───────────────────────────────────────────────────────────────────┐
│                        REST API (Port 8080)                        │
│   /api/v1/auth   /api/v1/loans   /swagger-ui.html                 │
└─────────────────────────┬─────────────────────────────────────────┘
                          │ JWT Filter (Spring Security)
┌─────────────────────────▼─────────────────────────────────────────┐
│                       Service Layer                                │
│  LoanService  │  AuthService  │  EligibilityEngine                │
└──────┬─────────────────────────────────┬────────────────────────── ┘
       │                                 │
┌──────▼──────┐              ┌───────────▼──────────────────────────┐
│  MySQL DB   │              │          RabbitMQ Exchange            │
│  (JPA/ORM)  │              │  loan.eligibility.queue              │
│             │              │  loan.approval.queue                  │
│  • users    │              │  loan.disbursement.queue             │
│  • loans    │              └──────────────────────────────────────┘
│  • docs     │
│  • audit    │
└─────────────┘
```

### Loan State Machine

```
PENDING_ELIGIBILITY → ELIGIBLE → DOCUMENT_PENDING → DOCUMENT_VERIFIED
                   ↘ INELIGIBLE        ↓
                              UNDER_REVIEW → APPROVED → DISBURSED → CLOSED
                                          ↘ REJECTED
```

---

## 🚀 Features

| Feature | Details |
|---|---|
| **JWT Authentication** | Stateless auth with role-based access (Applicant, Loan Officer, Admin) |
| **Eligibility Engine** | CIBIL score check, FOIR calculation, loan-to-income ratio |
| **Risk-Based Pricing** | Interest rate 8.5%–12.5% auto-assigned by CIBIL score band |
| **EMI Calculator** | Reducing balance EMI formula |
| **RabbitMQ Pipeline** | 3 queues: eligibility → approval → disbursement events |
| **Audit Logging** | Every state change logged with actor, timestamp, and reason |
| **Document Management** | Upload and verification workflow per loan application |
| **Swagger UI** | Interactive API docs at `/swagger-ui.html` |
| **Paginated APIs** | All list endpoints support pagination and sorting |

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.0 |
| Security | Spring Security + JWT (JJWT 0.11.5) |
| Persistence | Spring Data JPA + Hibernate |
| Database | MySQL 8.0 |
| Messaging | RabbitMQ 3.13 + Spring AMQP |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Testing | JUnit 5 + Mockito + Spring Boot Test |
| Build | Maven |
| Container | Docker + Docker Compose |

---

## ⚡ Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose

### Option 1 — Docker Compose (Recommended)

```bash
git clone https://github.com/akshay-deshpande8888/loan-disbursement-service.git
cd loan-disbursement-service

# Start MySQL + RabbitMQ + App
docker-compose up -d

# Check logs
docker-compose logs -f app
```

### Option 2 — Run Locally

```bash
# 1. Start infrastructure
docker-compose up -d mysql rabbitmq

# 2. Configure application.properties
#    Set spring.datasource.password and jwt.secret

# 3. Build and run
mvn clean install -DskipTests
mvn spring-boot:run
```

The app starts on **http://localhost:8080**

---

## 📖 API Reference

### Swagger UI

```
http://localhost:8080/swagger-ui.html
```

### Authentication

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "fullName": "Akshay Deshpande",
  "email": "akshay@bank.com",
  "password": "SecurePass123",
  "role": "ROLE_APPLICANT"
}
```

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "akshay@bank.com",
  "password": "SecurePass123"
}
```

Response includes `token` — use it as `Authorization: Bearer <token>` in subsequent requests.

---

### Submit Loan Application

```http
POST /api/v1/loans
Authorization: Bearer <token>

{
  "loanType": "HOME_LOAN",
  "requestedAmount": 2000000,
  "tenureMonths": 240,
  "annualIncome": 1200000,
  "cibilScore": 750,
  "existingEmis": 5000
}
```

### Check Eligibility

```http
GET /api/v1/loans/{applicationNumber}/eligibility
Authorization: Bearer <token>
```

### Loan Officer Approval

```http
PUT /api/v1/loans/{applicationNumber}/approve
Authorization: Bearer <loan-officer-token>

{
  "approved": true,
  "approvedAmount": 1800000,
  "interestRate": 9.50,
  "reviewerNotes": "Approved based on stable income and good CIBIL"
}
```

### Disburse Funds

```http
POST /api/v1/loans/{applicationNumber}/disburse
Authorization: Bearer <applicant-token>

{
  "bankAccountNumber": "12345678901234",
  "ifscCode": "HDFC0001234",
  "remarks": "Please transfer to savings account"
}
```

### View Audit Trail

```http
GET /api/v1/loans/{applicationNumber}/audit
Authorization: Bearer <token>
```

---

## 🧪 Running Tests

```bash
# Unit tests only
mvn test

# With coverage report
mvn test jacoco:report
# Report at: target/site/jacoco/index.html
```

---

## 📁 Project Structure

```
src/
├── main/java/com/akshay/loan/
│   ├── config/           # Security, RabbitMQ, OpenAPI config
│   ├── controller/       # REST endpoints (Auth, Loan)
│   ├── dto/              # Request/Response objects with validation
│   ├── entity/           # JPA entities (User, LoanApplication, AuditLog, LoanDocument)
│   ├── enums/            # LoanStatus, LoanType, DocumentType, Role
│   ├── exception/        # Custom exceptions + Global handler
│   ├── messaging/        # RabbitMQ event publisher and consumers
│   ├── repository/       # Spring Data JPA repositories
│   └── service/          # Business logic (LoanService, AuthService)
└── test/
    └── java/com/akshay/loan/
        └── service/      # Unit tests (JUnit 5 + Mockito)
```

---

## 🔐 RBAC Permissions

| Endpoint | APPLICANT | LOAN_OFFICER | ADMIN |
|---|---|---|---|
| POST `/loans` | ✅ | ❌ | ✅ |
| GET `/loans/my` | ✅ | ❌ | ✅ |
| GET `/loans` (all) | ❌ | ✅ | ✅ |
| PUT `/loans/*/approve` | ❌ | ✅ | ✅ |
| POST `/loans/*/disburse` | ✅ | ❌ | ✅ |
| GET `/loans/*/audit` | ✅ | ✅ | ✅ |

---

## 💡 Eligibility Rules

| Criterion | Rule |
|---|---|
| Minimum CIBIL score | ≥ 650 |
| FOIR (Fixed Obligation to Income Ratio) | ≤ 50% of monthly income |
| Loan-to-income ratio | ≤ 20× annual income |

### Interest Rate by CIBIL Band

| CIBIL Score | Interest Rate |
|---|---|
| 800–900 | 8.50% p.a. |
| 750–799 | 9.50% p.a. |
| 700–749 | 10.50% p.a. |
| 650–699 | 11.50% p.a. |
| < 650 | Ineligible |

---

## 🔧 Configuration

Key properties in `application.properties`:

```properties
# JWT
jwt.secret=<base64-encoded-256-bit-secret>
jwt.expiration.ms=86400000    # 24 hours

# RabbitMQ queues
loan.rabbitmq.queue.eligibility=loan.eligibility.queue
loan.rabbitmq.queue.approval=loan.approval.queue
loan.rabbitmq.queue.disbursement=loan.disbursement.queue
```

---

## 📊 RabbitMQ Management

Access the RabbitMQ management console at:

```
http://localhost:15672
Username: guest | Password: guest
```

You'll see all 3 queues and message flow in real time.

---

## 🤝 Author

**Akshay Deshpande**

- 📧 akshaydeshpande0037@gmail.com


