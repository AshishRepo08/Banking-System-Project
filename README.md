# Banking System

A microservices-based banking and payments project built with Java 17 and Spring Boot. The system demonstrates account management, money transfers, fraud screening, OTP verification, Razorpay payment orders, Kafka event streaming, Redis caching, and API gateway rate limiting.
## Services

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Routes REST requests and applies Redis-backed rate limiting |
| Account Service | 8081 | Creates accounts, manages balances, and handles Saga compensation |
| Transaction Service | 8082 | Initiates transfers, verifies OTP, and tracks transaction state |
| Payment Service | 8083 | Creates Razorpay orders and processes payment webhooks |
| Fraud Detection Service | 8084 | Checks velocity, transaction amount, and balance percentage |
| Notification Service | 8085 | Consumes events and logs transaction alerts |

## Architecture

The services communicate through REST for synchronous operations and Apache Kafka for event-driven workflows.

- Redis is used for fraud-detection counters and API gateway rate limiting.
- Kafka coordinates transaction, fraud, notification, and payment events.
- MySQL stores account, transaction, and payment data.
- The transaction Saga deducts sender funds, checks for fraud, requests OTP verification when required, and credits or refunds funds according to the result.
- OpenFeign connects the transaction and fraud services to the account service.

## Kafka Event Topics

| Topic | Producer | Consumer |
|---|---|---|
| `transaction.initiated` | Transaction Service | Fraud Detection Service |
| `verification.required` | Fraud Detection Service | Transaction Service |
| `transaction.otp.generated` | Transaction Service | Notification Service |
| `fraud.check.clean` | Fraud Detection Service | Transaction Service |
| `transaction.completed` | Transaction Service | Account and Notification Services |
| `fraud.detected` | Transaction Service | Account and Notification Services |
| `transaction.refunded` | Transaction Service | Account and Notification Services |
| `payment.completed` | Payment Service | Notification Service |
| `payment.failed` | Payment Service | Notification Service |

## Prerequisites

- Java 17
- Maven 3.9+ or the included Maven Wrapper
- Docker and Docker Compose
- MySQL 8+
- A Razorpay account for live payment testing

## Getting Started

### 1. Start infrastructure

Run Redis, Kafka, and Zookeeper:

```powershell
docker compose up -d
```

MySQL is not currently enabled in `docker-compose.yml`. Start a local MySQL instance on port `3306`, or add MySQL to the Compose file and update the service database URLs.

### 2. Configure environment variables

Set MySQL credentials for every service that uses a database:

```powershell
$env:MYSQL_USERNAME="root"
$env:MYSQL_PASSWORD="your-password"
```

Configure Razorpay values in `payment-service/src/main/resources/application.yaml` or through environment variables:

```yaml
razorpay:
  key-id: rzp_live_or_test_key
  key-secret: your-key-secret
  webhook-secret: your-webhook-secret
```

### 3. Create databases

The services use `createDatabaseIfNotExist=true`, so MySQL can create the following databases automatically:

- `account_db`
- `transaction_db`
- `payment_db`

### 4. Run the services

Open separate terminals for each service:

```powershell
cd account-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd transaction-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd fraud-detection-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd payment-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd notification-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd api-gateway
.\mvnw.cmd spring-boot:run
```

## API Endpoints

The API gateway exposes the account, transaction, and payment routes on `http://localhost:8080`.

### Create an account

```http
POST /api/v1/accounts
Content-Type: application/json

{
  "accountHolderName": "John Doe",
  "email": "john@example.com",
  "phone": "9876543210",
  "accountType": "SAVINGS",
  "initialDeposit": 1000
}
```

Supported account types:

- `SAVINGS`
- `CURRENT`
- `FIXED_DEPOSIT`

### Account endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/accounts` | Create an account |
| `GET` | `/api/v1/accounts/{accountNumber}` | Get account details |
| `GET` | `/api/v1/accounts/{accountNumber}/balance` | Get account balance |
| `PUT` | `/api/v1/accounts/{accountNumber}/block` | Block an account |
| `PUT` | `/api/v1/accounts/{accountNumber}/deduct?amount=100` | Deduct balance |
| `PUT` | `/api/v1/accounts/{accountNumber}/credit?amount=100` | Credit balance |

### Initiate a transfer

```http
POST /api/v1/transactions/transfer
Content-Type: application/json

{
  "senderAccountNumber": "ACCOUNT_NUMBER_1",
  "receiverAccountNumber": "ACCOUNT_NUMBER_2",
  "amount": 250,
  "description": "Monthly transfer"
}
```

### Transaction endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/transactions/transfer` | Initiate a transfer |
| `GET` | `/api/v1/transactions/{transactionId}` | Get transaction details |
| `GET` | `/api/v1/transactions/account/{accountNumber}` | Get transaction history |
| `POST` | `/api/v1/transactions/{transactionId}/verify?otp=123456` | Verify transaction OTP |

### Create a Razorpay order

```http
POST /api/v1/payments/create-order
Content-Type: application/json

{
  "accountNumber": "ACCOUNT_NUMBER_1",
  "amount": 500,
  "description": "Wallet payment"
}
```

Razorpay sends payment status updates to `POST /api/v1/payments/webhook`.

## Running Tests

Run tests for one service:

```powershell
cd account-service
.\mvnw.cmd test
```

Repeat the command in each service directory.

## Health Checks

Spring Boot Actuator health endpoints are enabled on each service:

```text
http://localhost:8081/actuator/health
http://localhost:8082/actuator/health
http://localhost:8083/actuator/health
http://localhost:8084/actuator/health
http://localhost:8085/actuator/health
http://localhost:8080/actuator/health
```

Gateway route information is available at:

```text
http://localhost:8080/actuator/gateway/routes
```

## Current Notes

- Notification service alerts are currently written to application logs; real SMS or email delivery is not implemented.
- Kafka and Redis must be running before the dependent services start.
- Local configuration points services to `localhost`; Docker networking requires the advertised host names and URLs to be adjusted when services run in containers.
- Payment webhook signature and payload validation should be implemented before production use.
- The repository contains compiled `target` directories and IDE files; the project is suitable for local development and needs cleanup for a production-focused distribution.
