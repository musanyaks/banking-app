<h1 align="center">🏦 Banking App</h1>

<p align="center">
  <a href="https://github.com/musanyaks/banking-app/actions/workflows/ci.yml"><img height="36" src="https://img.shields.io/github/actions/workflow/status/musanyaks/banking-app/ci.yml?branch=main&label=CI&style=for-the-badge&logo=githubactions&logoColor=white" alt="CI"></a>
  <img height="36" src="https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
  <img height="36" src="https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot">
  <img height="36" src="https://img.shields.io/badge/PostgreSQL-15-blue?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL">
  <img height="36" src="https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white" alt="Docker">
</p>

<p align="center">A full-stack banking system with separate <b>customer</b> and <b>bank staff</b> portals and M-Pesa sandbox top-ups. Built with Java and Spring Boot as a learning project; <b>not for real money</b>.</p>

## 📋 Contents

[Features](#-features) · [Technology](#-technology-stack) · [Architecture](#-architecture) · [Quick start](#-quick-start) · [API](#-api-reference) · [Security](#-security) · [Data model](#-data-model) · [M-Pesa](#-m-pesa-sandbox-optional) · [Troubleshooting](#-troubleshooting) · [Roadmap](#-roadmap)

## ✨ Features

| Customers | Bank staff |
|---|---|
| Accounts and transfers with daily limits | Teller deposits and withdrawals |
| Beneficiaries and standing orders | Staff, manager and admin roles |
| Savings goals with their own accounts | Loan approval |
| Loans and repayments | Reversals with maker-checker |
| Bills and airtime (simulated) | Fraud alerts |
| M-Pesa top-up (sandbox) | Double-entry ledger check |
| Search, CSV, print and spending insights | Customer and account management |
| Two-factor login | Audit log |
| Notifications and support chat | Notifications and support replies |

**Security:** JWT authentication, role-based access, account ownership checks, BCrypt password hashing, login lockout, duplicate-payment protection and secrets kept out of the code.

## 🆕 Latest additions

- **React customer app** with a mobile-style home screen (`frontend/`)
- **Loan products** by employment status, with a calculator and automatic repayment
- **Savings options**, including fixed deposits locked until maturity or manager release
- **Airtime** by network, bills and insurance premiums (all simulated)
- **KYC** with a lower daily limit until verified
- **Virtual cards** (simulated) with freeze and per-purchase limit
- **Password reset** with recovery codes
- **Flyway** database migrations

### Run the React app

With the backend running, and Node.js 20 or newer:

```bash
cd frontend
npm install
npm run dev
```

Then open <http://localhost:5173>.

## 🛠 Technology stack

| Layer | Tools |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Web, Spring Data JPA, Spring Security |
| Database | PostgreSQL 15, Hibernate 6, HikariCP |
| Security | JWT (jjwt), BCrypt |
| Frontend | HTML, CSS and plain JavaScript |
| Tooling | Maven, Lombok, SpringDoc OpenAPI, Docker Compose |

## 🏗 Architecture

```mermaid
flowchart TB
    UI[Customer and staff dashboard] -->|REST + JWT| F[Security and audit filters]
    F --> C[Controllers]
    C --> S[Services]
    C --> R[Repositories]
    S --> R
    R --> D[(PostgreSQL)]
    C <-->|STK push, query and callback| M[M-Pesa sandbox]
```

```
src/main/java/com/banking/
├── config/       security, OpenAPI, startup data
├── controller/   REST endpoints
├── dto/          request and response objects
├── entity/       JPA entities
├── exception/    error handling
├── repository/   data access
├── security/     JWT and audit filters
└── service/      account and transaction logic
```

### How a transfer works

```mermaid
sequenceDiagram
    Customer->>API: Transfer with idempotency key
    API->>API: Check token, ownership and key
    API->>Database: Lock accounts, check funds and daily limit
    API->>Database: Debit, credit and record both sides
    API-->>Customer: Result
```

## 🚀 Quick start

You need Docker Desktop and Git Bash (or any Unix shell).

```bash
git clone https://github.com/musanyaks/banking-app.git
cd banking-app
printf 'DB_PASSWORD=%s\nJWT_SECRET=%s\nBANK_ADMIN_PASSWORD=%s\n' \
  "$(openssl rand -hex 24)" "$(openssl rand -hex 48)" "choose-a-strong-password" > .env
docker-compose up -d --build
```

Replace `choose-a-strong-password` before running.

- Dashboard: <http://localhost:8081/dashboard.html> (staff username: `bankadmin`)
- API docs: <http://localhost:8081/swagger-ui/index.html>

## 📡 API reference

Send `Authorization: Bearer <token>` with every request except registration, login and the M-Pesa callback.

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/auth/register` | Register | Public |
| POST | `/api/auth/login` | Get a token | Public |
| GET | `/api/me` | My profile | Signed in |
| PUT | `/api/me/password` | Change password | Signed in |
| POST, GET | `/api/accounts` | Open or list accounts | Signed in |
| GET | `/api/accounts/{number}` | Account details | Owner |
| PUT | `/api/accounts/{number}/status` | Freeze, close or activate | Staff |
| POST | `/api/transactions/transfer` | Transfer money | Owner |
| POST | `/api/transactions/deposit`, `/withdraw` | Teller cash | Staff |
| GET | `/api/transactions/user` | My history | Signed in |
| GET | `/api/transactions/account/{id}` | Account history | Owner |
| GET, POST | `/api/beneficiaries` | List or save | Signed in |
| DELETE | `/api/beneficiaries/{id}` | Remove | Owner |
| GET, POST | `/api/goals` | List or create goals | Signed in |
| POST | `/api/goals/{id}/move` | Save or release money | Owner |
| POST | `/api/mpesa/topup`, `/check` | Top up or check status | Signed in |
| POST | `/api/public/mpesa/{token}` | M-Pesa callback | Secret token |
| GET | `/api/bank/customers`, `/accounts`, `/transactions`, `/audit` | Bank records | Staff |
| PUT | `/api/bank/customers/{id}/status` | Suspend or activate | Staff |
| GET | `/api/dashboard/metrics` | Overview figures | Staff |

### Example

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"janedoe","password":"YourPassword@1"}'

curl -X POST http://localhost:8081/api/transactions/transfer \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: rent-2026-12" \
  -H "Content-Type: application/json" \
  -d '{"fromAccountNumber":"ACC...","toAccountNumber":"ACC...","amount":250}'
```

The API also includes `/api/loans`, `/api/standing-orders`, `/api/notifications`, `/api/support`, `/api/me/2fa` and, for staff, `/api/bank/loans`, `/reversals`, `/alerts`, `/users`, `/support` and `/ledger/mismatches`. See Swagger for details.

## 🔐 Security

- **Roles:** staff handle the teller desk; managers also approve loans and reversals; admins also manage users and view the audit log.
- **Passwords:** hashed with BCrypt, with complexity rules at registration.
- **Ownership checks:** customers can only use their own accounts.
- **Login lockout:** five failed attempts block the username for 15 minutes.
- **Daily transfer limit:** KES 100,000 or USD 1,000.
- **Audit log:** records change requests that pass security checks.
- **Secrets:** read from `.env`, which Git ignores.

## 🗃 Data model

```mermaid
erDiagram
    USER }o--o{ ROLE : has
    USER ||--o{ ACCOUNT : owns
    ACCOUNT ||--o{ TRANSACTION : records
    ACCOUNT ||--o{ SAVINGS_GOAL : funds
    ACCOUNT ||--o{ MPESA_PAYMENT : receives
```

## 📱 M-Pesa sandbox (optional)

Add your Daraja sandbox values and a public HTTPS address (for example from ngrok) to `.env`:

```
MPESA_KEY=
MPESA_SECRET=
MPESA_PASSKEY=
MPESA_CALLBACK_URL=
MPESA_CALLBACK_TOKEN=
```

## 🧯 Troubleshooting

| Problem | What to do |
|---|---|
| Port already in use | Change the left-hand port in `docker-compose.yml` |
| App not responding | Wait 40 seconds, then run `docker-compose logs --tail 40 app` |
| "M-Pesa is not configured" | Fill all five `MPESA_` values, then recreate the app |
| Callback never arrives | Check ngrok is running and matches `MPESA_CALLBACK_URL` |

## 🗺 Roadmap

- [ ] Staff screens in React
- [ ] Ledger as the source of balances
- [ ] Native mobile app
- [ ] Email or SMS notifications

## ⚠️ Known limitations

A learning project without independent security review. The ledger checks balances rather than deriving them, login lockout resets on restart, and automated tests cover only the main money and role rules.
