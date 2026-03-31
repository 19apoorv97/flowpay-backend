# FlowPay — Pooled Credit Card Payment Platform

A production-ready Spring Boot REST API that lets a group of users pool money together to auto-pay each other's credit card bills on time — while earning cashback from bond investments made with the pool surplus.

---

## Table of Contents

1. [Problem Statement](#problem-statement)
2. [How the Pool Model Works](#how-the-pool-model-works)
3. [FIFO Payment Logic](#fifo-payment-logic)
4. [Cashback Formula](#cashback-formula)
5. [Pool Liquidity Rules](#pool-liquidity-rules)
6. [Auto-Debit Timing](#auto-debit-timing)
7. [API Auth Flow](#api-auth-flow)
8. [Local Setup (Dev)](#local-setup-dev)
9. [Docker Setup (Prod)](#docker-setup-prod)
10. [Swagger / API Docs](#swagger--api-docs)
11. [Default Credentials](#default-credentials)
12. [Project Structure](#project-structure)

---

## Problem Statement

Credit card users often miss due dates due to cash-flow timing — money is available, but not on the right day. FlowPay solves this by:

- Collecting each member's bill amount via NACH mandate 3 days before their statement date
- Pooling all collected funds together
- Auto-paying bills on the due date using BBPS (Bharat Bill Payment System)
- Investing surplus pool funds in short-term bonds at 12% p.a.
- Distributing 60% of bond returns as cashback to members, proportional to their pool contribution

---

## How the Pool Model Works

```
Member A  ──NACH pull──►┐
Member B  ──NACH pull──►├──► Pool Account ──► BBPS Payment ──► Bank
Member C  ──NACH pull──►┘         │
                                  └──► Bond Investment (surplus)
                                             │
                                             └──► Cashback (60% to members)
```

1. **Mandate setup** — each member links their bank account via NACH e-mandate
2. **Statement sync** — the platform fetches card statements (via Account Aggregator or SMS/email parsing)
3. **NACH pull** — funds are debited 3 days before statement date into the pool
4. **FIFO payment** — on due date, bills are paid oldest-first from pool liquidity
5. **Bond investment** — when pool is GREEN and surplus > ₹10,000, funds are invested in bonds
6. **Cashback** — on the 1st of each month, bond returns are distributed proportionally

---

## FIFO Payment Logic

Bills are sorted by `due_date ASC` (oldest first) and paid sequentially from available liquidity.

Pool ledger entries are also allocated FIFO by `deposited_at ASC` — the oldest deposits are consumed first when paying bills.

```
Statements (sorted by due_date):
  1. Ananya — due Feb 5  — ₹12,500  ← paid first
  2. Rohan  — due Feb 20 — ₹18,750  ← paid second
  3. Priya  — due Feb 28 — ₹31,200  ← paid third

If pool liquid = ₹50,000:
  After paying Ananya → liquid = ₹37,500
  After paying Rohan  → liquid = ₹18,750
  Priya payment FAILS (insufficient) → attempt bond redemption
```

If liquidity is insufficient, the scheduler attempts to redeem the oldest ACTIVE bond before failing the payment.

---

## Cashback Formula

Bond returns for the previous month are distributed proportionally to pool contributions:

```
Total bond return for month M  = Σ(daily accrual across all active bonds)

User share (gross) = (user_avg_daily_contribution / total_avg_daily_corpus) × total_bond_return

User cashback (net) = gross × 60%
Platform fee        = gross × 40%
```

**Example** (January 2026):
- Total bond return: ₹5,000
- Ananya avg contribution: ₹12,500 | Rohan: ₹18,750 | Priya: ₹31,200
- Total corpus: ₹62,450

| Member  | Gross share | Net cashback (60%) | Platform fee (40%) |
|---------|-------------|--------------------|--------------------|
| Ananya  | ₹1,000      | ₹600               | ₹400               |
| Rohan   | ₹1,500      | ₹900               | ₹600               |
| Priya   | ₹2,500      | ₹1,500             | ₹1,000             |

Cashback is credited directly to the member's in-app wallet.

---

## Pool Liquidity Rules

| Status     | Liquidity ratio  | Action                                              |
|------------|------------------|-----------------------------------------------------|
| 🟢 GREEN   | > 15%            | Normal operations; surplus can be invested in bonds |
| 🟡 YELLOW  | 5% – 15%         | No new bond investments; existing bonds continue    |
| 🔴 RED     | < 5%             | Admin alerted; attempt bond redemption for payments |

Liquidity ratio = `(liquid_balance / total_corpus) × 100`

Liquidity snapshots are logged every time the pool is recalculated (after each payment cycle and daily accrual run).

---

## Auto-Debit Timing

```
Statement date (e.g. 25th)
        │
        └─── Mandate pull scheduled for: statement_date - 3 days (= 22nd)
                      │
                      └─── NACH pull executes at 06:00 AM on 22nd
                                    │
                                    └─── Funds enter pool as DEPOSITED ledger entry
                                                  │
                                                  └─── FIFO payment runs at 07:00 AM on due date
```

**Scheduled jobs:**

| Job                      | Cron         | Description                                    |
|--------------------------|--------------|------------------------------------------------|
| MandatePullScheduler     | 0 0 6 * * *  | Pull funds from members via NACH               |
| FIFOPaymentProcessor     | 0 0 7 * * *  | Pay pending bills oldest-due-date first        |
| LiquidityMonitor         | 0 0 8 * * *  | Log liquidity snapshot; alert if RED           |
| BondInvestmentJob        | 0 0 9 * * *  | Invest surplus when GREEN                      |
| BondAccrualJob           | 0 0 10 * * * | Apply daily 12% p.a. accrual to active bonds   |
| CashbackCalculatorJob    | 0 0 9 1 * *  | Distribute monthly bond returns on 1st         |
| StatementSyncJob         | 0 0 10 1 * * | Sync card statements on 1st of month           |

---

## API Auth Flow

FlowPay uses **stateless JWT** authentication with refresh token rotation.

```
POST /api/auth/register  →  { accessToken, refreshToken }
POST /api/auth/login     →  { accessToken, refreshToken }

All protected endpoints:
  Header: Authorization: Bearer <accessToken>

Token refresh (before expiry):
POST /api/auth/refresh   →  { accessToken, refreshToken }  (old refresh token is revoked)

Logout:
POST /api/auth/logout    →  revokes refresh token in DB
```

- Access token expires in **15 minutes**
- Refresh token expires in **7 days**
- Refresh tokens are stored as SHA-256 hashes in the database
- Rate limiting: max **5 requests/minute** per IP on `/api/auth/**`

---

## Local Setup (Dev)

**Prerequisites:** Java 17+, Maven 3.9+

```bash
# Clone and build
git clone <repo-url>
cd flowpay-backend

# Run with dev profile (H2 in-memory DB, no mail required)
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# The API starts on http://localhost:8080
# H2 console: http://localhost:8080/h2-console  (JDBC URL: jdbc:h2:mem:flowpaydb)
# Swagger UI:  http://localhost:8080/swagger-ui/index.html
```

---

## Docker Setup (Prod)

```bash
# Copy and fill in environment variables
cp .env.example .env
# Edit .env with your DB password, JWT secret, mail credentials

# Build and start all services
docker compose up -d --build

# View logs
docker compose logs -f flowpay-api

# Services:
#   flowpay-api  →  http://localhost:8080
#   pgadmin      →  http://localhost:5050  (admin@flowpay.com / pgadmin123)
#   postgres     →  localhost:5432

# Stop everything
docker compose down
```

---

## Swagger / API Docs

| Environment | URL                                         |
|-------------|---------------------------------------------|
| Dev (local) | http://localhost:8080/swagger-ui/index.html |
| Docker      | http://localhost:8080/swagger-ui/index.html |

Click **Authorize** → enter `Bearer <accessToken>` to test protected endpoints.

---

## Default Credentials

| Role  | Email                | Password   |
|-------|----------------------|------------|
| ADMIN | admin@flowpay.com    | Admin@123  |
| USER  | ananya@example.com   | Demo@123   |
| USER  | rohan@example.com    | Demo@123   |
| USER  | priya@example.com    | Demo@123   |

> **Note:** Change all passwords before deploying to production.

---

## Project Structure

```
src/
├── main/java/com/flowpay/
│   ├── FlowPayApplication.java
│   ├── config/          # Security, JWT, CORS, Swagger, Audit, AppProperties
│   ├── controller/      # 10 REST controllers (auth, user, card, pool, bond, cashback, admin, webhook)
│   ├── dto/
│   │   ├── request/     # 13 request DTOs
│   │   └── response/    # 20 response DTOs
│   ├── entity/          # 11 JPA entities
│   ├── enums/           # 11 enums
│   ├── exception/       # Custom exceptions + GlobalExceptionHandler
│   ├── mapper/          # 6 MapStruct mappers
│   ├── repository/      # 11 Spring Data JPA repositories
│   ├── scheduler/       # 7 @Scheduled jobs
│   ├── security/        # JwtAuthenticationFilter, RateLimitingFilter, UserDetailsService
│   ├── service/         # 10 business logic services
│   └── util/            # ApiResponse, JwtUtil, PoolCalculator, DateUtil
├── main/resources/
│   ├── application.yml
│   ├── application-dev.yml    # H2
│   ├── application-prod.yml   # PostgreSQL
│   └── db/migration/          # Flyway V1–V13
└── test/java/com/flowpay/
    ├── service/               # Unit tests (Mockito)
    └── integration/           # Integration tests (@SpringBootTest + H2)
```

---

## Tech Stack

| Layer           | Technology                                |
|-----------------|-------------------------------------------|
| Framework       | Spring Boot 3.2.3                         |
| Security        | Spring Security + JJWT 0.11.5             |
| Persistence     | Spring Data JPA + Hibernate               |
| DB (dev)        | H2 (in-memory)                            |
| DB (prod)       | PostgreSQL 15                             |
| Migrations      | Flyway                                    |
| Mapping         | MapStruct 1.5.5                           |
| Boilerplate     | Lombok 1.18.30                            |
| API Docs        | Springdoc OpenAPI 2.3.0                   |
| Build           | Maven 3.9                                 |
| Containerisation| Docker + Docker Compose                   |
