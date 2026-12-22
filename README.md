# 🏦 Banking Application - Production-Ready Spring Boot System

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue.svg)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Ready-blue.svg)](https://www.docker.com/)

A production-grade banking application built with Spring Boot 3.2, featuring JWT authentication, transaction processing, and microservices-ready architecture.

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [API Documentation](#api-documentation)
- [Architecture](#architecture)
- [Security](#security)
- [Database Schema](#database-schema)
- [Testing](#testing)
- [Deployment](#deployment)
- [Monitoring](#monitoring)
- [Performance Optimization](#performance-optimization)
- [Troubleshooting](#troubleshooting)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [License](#license)

## Overview

This banking application is a **production-ready**, enterprise-grade system built with modern Java and Spring Boot best practices. It demonstrates real-world implementation of critical banking operations including user authentication, account management, and secure transaction processing.

### Key Highlights

- ✅ **Production-Ready**: Battle-tested architecture with proper error handling, logging, and monitoring
- ✅ **Security-First**: JWT authentication, role-based access control, and secure transaction processing
- ✅ **Scalable**: Designed for horizontal scaling with stateless architecture
- ✅ **Well-Documented**: Comprehensive API documentation with Swagger/OpenAPI
- ✅ **Containerized**: Docker and Docker Compose support for easy deployment
- ✅ **Test Coverage**: Unit and integration tests with TestContainers

## Features

### Core Banking Operations

| Feature | Description | Status |
|---------|-------------|--------|
| **User Management** | Registration, authentication, profile management | ✅ Complete |
| **Account Management** | Create, view, update, and manage bank accounts | ✅ Complete |
| **Transaction Processing** | Deposits, withdrawals, and transfers with ACID compliance | ✅ Complete |
| **Balance Management** | Real-time balance tracking with optimistic/pessimistic locking | ✅ Complete |
| **Transaction History** | Paginated transaction history with filtering | ✅ Complete |

### Security Features

- 🔐 **JWT Authentication** - Stateless authentication with configurable token expiration
- 🔑 **Role-Based Access Control (RBAC)** - Four distinct roles: CUSTOMER, STAFF, MANAGER, ADMIN
- 🛡️ **Password Encryption** - BCrypt hashing with configurable strength
- 🚫 **CSRF Protection** - Built-in Spring Security CSRF protection
- 🌐 **CORS Configuration** - Configurable cross-origin resource sharing
- 🔒 **Input Validation** - Comprehensive request validation with Bean Validation

### Technical Features

- 📊 **Audit Trail** - Automatic timestamp tracking for all entities
- 🔄 **Transaction Management** - ACID-compliant operations with rollback support
- 📝 **Structured Logging** - Configurable logging with SLF4J and Logback
- 🐳 **Docker Support** - Multi-stage Docker builds for optimized images
- 📈 **Health Checks** - Spring Boot Actuator endpoints for monitoring
- 📖 **API Documentation** - Interactive Swagger UI documentation

## Technology Stack

### Core Framework
- **Java 17** - LTS version with modern language features
- **Spring Boot 3.2.0** - Latest stable release
- **Spring Framework 6.x** - Core framework

### Spring Ecosystem
- Spring Web - RESTful API development
- Spring Data JPA - Data persistence and repository pattern
- Spring Security - Authentication and authorization
- Spring Boot Actuator - Production-ready monitoring
- Spring Validation - Request/response validation

### Data & Database
- **PostgreSQL 15** - Primary database
- **Hibernate 6.x** - ORM implementation
- **H2 Database** - In-memory database for testing

### Security & Authentication
- **JWT (jjwt 0.12.3)** - JSON Web Token implementation
- **BCrypt** - Password hashing algorithm

### Development Tools
- **Lombok** - Boilerplate code reduction
- **MapStruct** - Object mapping
- **SpringDoc OpenAPI** - API documentation generation

### Testing
- **JUnit 5** - Unit testing framework
- **Mockito** - Mocking framework
- **Spring Boot Test** - Integration testing
- **TestContainers** - Docker-based integration testing

### DevOps & Deployment
- **Docker** - Containerization
- **Docker Compose** - Multi-container orchestration
- **Maven** - Build and dependency management

## Prerequisites

Before running this application, ensure you have the following installed:

| Requirement | Version | Purpose |
|-------------|---------|---------|
| **Java JDK** | 17+ | Runtime environment |
| **Maven** | 3.6+ | Build tool |
| **PostgreSQL** | 15+ | Primary database |
| **Docker** | 20.x+ | Containerization (optional) |
| **Docker Compose** | 2.x+ | Multi-container setup (optional) |

## Quick Start

### Option 1: Run with Maven (Local Development)

1. **Clone and Navigate**
   ```bash
   git clone <repository-url>
   cd banking-app
   ```

2. **Create PostgreSQL Database**
   ```sql
   CREATE DATABASE banking_db;
   CREATE USER banking_user WITH PASSWORD 'your_password';
   GRANT ALL PRIVILEGES ON DATABASE banking_db TO banking_user;
   ```

3. **Configure Application**

   Edit `src/main/resources/application.yml`:
   ```yaml
   spring:
     datasource:
       url: jdbc:postgresql://localhost:5432/banking_db
       username: postgres
       password: your_password_here
   ```

4. **Build and Run**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

5. **Verify Application**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

### Option 2: Run with Docker Compose (Recommended)

1. **Start All Services**
   ```bash
   docker-compose up -d
   ```

2. **Verify Services**
   ```bash
   curl http://localhost:8080/actuator/health
   docker-compose exec db pg_isready -U postgres
   ```

3. **Stop Services**
   ```bash
   docker-compose down
   ```

## API Documentation

### Swagger UI

Access the interactive API documentation at:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### API Endpoints Overview

#### Authentication Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| `POST` | `/api/auth/register` | Register a new user | ❌ No |
| `POST` | `/api/auth/login` | Authenticate user and get JWT | ❌ No |

#### Account Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| `POST` | `/api/accounts` | Create a new account | ✅ Yes |
| `GET` | `/api/accounts` | Get all user accounts | ✅ Yes |
| `GET` | `/api/accounts/{accountNumber}` | Get account by number | ✅ Yes |
| `PUT` | `/api/accounts/{accountNumber}/status` | Update account status | ✅ Yes |

#### Transaction Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| `POST` | `/api/transactions/deposit` | Deposit money | ✅ Yes |
| `POST` | `/api/transactions/withdraw` | Withdraw money | ✅ Yes |
| `POST` | `/api/transactions/transfer` | Transfer between accounts | ✅ Yes |
| `GET` | `/api/transactions/account/{accountId}` | Get account transactions | ✅ Yes |
| `GET` | `/api/transactions/user` | Get user transactions | ✅ Yes |

### API Usage Examples

#### 1. Register a New User

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "johndoe",
    "email": "john.doe@example.com",
    "password": "SecurePass123!",
    "firstName": "John",
    "lastName": "Doe",
    "phoneNumber": "+1234567890"
  }'
```

#### 2. Login and Get JWT Token

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "johndoe",
    "password": "SecurePass123!"
  }'
```

#### 3. Create a Bank Account

```bash
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "accountType": "SAVINGS",
    "initialDeposit": 1000.00,
    "currency": "USD"
  }'
```

#### 4. Deposit Money

```bash
curl -X POST http://localhost:8080/api/transactions/deposit \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "accountNumber": "ACC123456789012",
    "amount": 500.00,
    "description": "Monthly salary deposit"
  }'
```

#### 5. Transfer Money

```bash
curl -X POST http://localhost:8080/api/transactions/transfer \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "fromAccountNumber": "ACC123456789012",
    "toAccountNumber": "ACC987654321098",
    "amount": 250.00,
    "description": "Rent payment",
    "recipientName": "Jane Smith"
  }'
```

## Architecture

### High-Level Architecture

```
Client Applications (Web, Mobile, Third-Party)
              ↓
    API Gateway / Load Balancer
              ↓
    Spring Boot Application
    ├── Controller Layer
    ├── Service Layer
    └── Repository Layer
              ↓
    PostgreSQL Database
```

### Package Structure

```
com.banking/
├── config/              # Configuration classes
├── controller/          # REST API endpoints
├── dto/                 # Data Transfer Objects
│   ├── request/
│   └── response/
├── entity/              # JPA entities
├── exception/           # Custom exceptions
├── repository/          # Data access layer
├── security/            # Security components
└── service/             # Business logic
```

### Design Patterns Used

| Pattern | Implementation | Purpose |
|---------|---------------|---------|
| **Repository Pattern** | Spring Data JPA | Data access abstraction |
| **DTO Pattern** | Request/Response DTOs | API contract separation |
| **Builder Pattern** | Lombok `@Builder` | Object construction |
| **Factory Pattern** | Entity builders | Entity creation |
| **Singleton Pattern** | Spring Beans | Component lifecycle |
| **Strategy Pattern** | Transaction types | Transaction processing |

## Security

### Authentication Flow

1. Client sends login request
2. Server verifies credentials against database
3. Server generates JWT token
4. Client includes JWT in Authorization header for subsequent requests
5. Server validates JWT on each request
6. Server processes authorized requests

### Role-Based Access Control (RBAC)

| Role | Permissions |
|------|-------------|
| **ROLE_CUSTOMER** | View own accounts, make transactions, view own transaction history |
| **ROLE_STAFF** | Customer permissions + view all customers, assist with account issues |
| **ROLE_MANAGER** | Staff permissions + approve/deny applications, generate reports |
| **ROLE_ADMIN** | Full system access, manage users, configure system settings |

### Security Best Practices Implemented

1. **Password Security**
   - BCrypt hashing with strength 10
   - Password validation with regex patterns
   - Minimum 8 characters with complexity requirements

2. **JWT Security**
   - HMAC-SHA256 signing
   - Configurable token expiration
   - Token validation on every request

3. **Input Validation**
   - Bean Validation annotations
   - Custom validation patterns
   - SQL injection prevention through JPA

4. **Transaction Security**
   - Pessimistic locking for concurrent operations
   - ACID compliance
   - Atomic transfer operations

## Database Schema

### Entity Relationship Diagram

```
User (1) ──── (N) Account (1) ──── (N) Transaction
  │
  └── (M:N) Role (via user_roles table)
```

### Database Indexes

```sql
-- Performance indexes
CREATE INDEX idx_user_username ON users(username);
CREATE INDEX idx_user_email ON users(email);
CREATE INDEX idx_account_number ON accounts(account_number);
CREATE INDEX idx_account_user ON accounts(user_id);
CREATE INDEX idx_transaction_account ON transactions(account_id);
CREATE INDEX idx_transaction_date ON transactions(created_at);
CREATE INDEX idx_transaction_ref ON transactions(transaction_reference);
```

## Testing

### Test Structure

```
src/test/java/com/banking/
├── controller/
│   ├── AuthControllerTest.java
│   ├── AccountControllerTest.java
│   └── TransactionControllerTest.java
├── service/
│   ├── AccountServiceTest.java
│   └── TransactionServiceTest.java
├── repository/
│   └── AccountRepositoryTest.java
└── integration/
    └── BankingApplicationIntegrationTest.java
```

### Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=AccountServiceTest

# Run with coverage
mvn test jacoco:report

# Run integration tests only
mvn verify -Pintegration-test
```

## Deployment

### Docker Deployment

#### Build and Push to Registry

```bash
# Build image
docker build -t banking-app:latest .

# Tag for registry
docker tag banking-app:latest your-registry.com/banking-app:v1.0.0

# Push to registry
docker push your-registry.com/banking-app:v1.0.0
```

#### Run in Production

```bash
docker run -d \
  --name banking-app \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://prod-db:5432/banking_db \
  -e SPRING_DATASOURCE_USERNAME=${DB_USER} \
  -e SPRING_DATASOURCE_PASSWORD=${DB_PASSWORD} \
  -e APP_JWT_SECRET=${JWT_SECRET} \
  --restart unless-stopped \
  your-registry.com/banking-app:v1.0.0
```

### Kubernetes Deployment

Complete Kubernetes deployment YAML files are provided in the project for:
- Deployment with 3 replicas
- Service (LoadBalancer)
- Ingress configuration
- Secret management
- Resource limits and requests
- Liveness and readiness probes

## Monitoring

### Spring Boot Actuator Endpoints

| Endpoint | Description |
|----------|-------------|
| `/actuator/health` | Application health status |
| `/actuator/info` | Application information |
| `/actuator/metrics` | Application metrics |
| `/actuator/env` | Environment properties |
| `/actuator/loggers` | Logging configuration |

### Health Check Example

```bash
curl http://localhost:8080/actuator/health
```

## Performance Optimization

### Database Optimization

1. **Connection Pooling** (HikariCP)
   ```yaml
   spring:
     datasource:
       hikari:
         maximum-pool-size: 20
         minimum-idle: 10
         connection-timeout: 30000
   ```

2. **JPA Batch Processing**
   ```yaml
   spring:
     jpa:
       properties:
         hibernate:
           jdbc:
             batch_size: 50
           order_inserts: true
           order_updates: true
   ```

3. **Query Optimization**
   - Use `@EntityGraph` for eager fetching
   - Implement pagination for large datasets
   - Use native queries for complex operations

### Caching Strategy

```java
@Service
public class AccountService {

    @Cacheable(value = "accounts", key = "#accountNumber")
    public AccountResponse getAccountByNumber(String accountNumber) {
        // ...
    }

    @CacheEvict(value = "accounts", key = "#accountNumber")
    public AccountResponse updateAccountStatus(String accountNumber, AccountStatus status) {
        // ...
    }
}
```

## Troubleshooting

### Common Issues

#### 1. Database Connection Failed

**Error:** `Unable to open JDBC Connection`

**Solution:**
```bash
# Check PostgreSQL is running
sudo systemctl status postgresql

# Check connection
psql -U postgres -d banking_db

# Verify credentials in application.yml
```

#### 2. JWT Token Invalid

**Error:** `JWT signature does not match`

**Solution:**
- Ensure the same JWT secret is used across all instances
- Check token expiration time
- Verify token format in Authorization header

#### 3. Transaction Rollback

**Error:** `Transaction rolled back because it has been marked as rollback-only`

**Solution:**
- Check for exceptions in transaction methods
- Verify database constraints
- Review transaction propagation settings

### Debug Mode

Enable debug logging:

```yaml
logging:
  level:
    org.springframework: DEBUG
    org.hibernate: DEBUG
    com.banking: TRACE
```

## Roadmap

### Version 1.0 (Current)
- ✅ User authentication and authorization
- ✅ Account management
- ✅ Transaction processing
- ✅ Docker support

### Version 1.1 (Planned)
- 🔲 Email notifications
- 🔲 SMS alerts
- 🔲 Two-factor authentication
- 🔲 Account statements (PDF)

### Version 2.0 (Future)
- 🔲 Microservices architecture
- 🔲 Event-driven messaging (Kafka)
- 🔲 API Gateway
- 🔲 Distributed tracing

### Version 3.0 (Long-term)
- 🔲 Machine learning fraud detection
- 🔲 Real-time analytics dashboard
- 🔲 Mobile app support
- 🔲 Blockchain integration

## Contributing

We welcome contributions! Please follow these steps:

1. **Fork the repository**
   ```bash
   git clone https://github.com/your-username/banking-app.git
   cd banking-app
   ```

2. **Create a feature branch**
   ```bash
   git checkout -b feature/amazing-feature
   ```

3. **Make your changes**
   - Follow coding standards
   - Write unit tests
   - Update documentation

4. **Run tests**
   ```bash
   mvn clean install
   mvn test
   ```

5. **Commit your changes**
   ```bash
   git commit -m 'Add amazing feature'
   ```

6. **Push to the branch**
   ```bash
   git push origin feature/amazing-feature
   ```

7. **Open a Pull Request**

### Coding Standards

- Follow Java naming conventions
- Use meaningful variable names
- Write JavaDoc for public methods
- Maintain test coverage above 80%
- Follow Spring Boot best practices

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

---

**Built with ❤️ using Spring Boot 3.2**

For questions or support, please open an issue on GitHub.
