# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Run with H2 in-memory DB (no external dependencies needed)
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Build fat JAR
mvn clean package -DskipTests

# Run all tests (uses H2, no DB needed)
mvn test

# Run a single test class
mvn test -Dtest=PaymentServiceTest

# Run a single integration test
mvn test -Dtest=FlowPayIntegrationTest

# Docker (prod — PostgreSQL + pgadmin)
docker compose up -d --build
```

Dev endpoints: API on `http://localhost:8080`, H2 console at `/h2-console` (JDBC URL: `jdbc:h2:mem:flowpaydb`), Swagger at `/swagger-ui/index.html`.

## Architecture

### Request Flow
```
HTTP → RateLimitingFilter → JwtAuthenticationFilter → Controller → Service → Repository → H2/PostgreSQL
```

All controllers return `ResponseEntity<ApiResponse<T>>`. `ApiResponse` wraps every response with `success`, `message`, `data`, `errorCode`, and `timestamp` fields.

### Auth
- Stateless JWT: 15-minute access tokens, 7-day refresh tokens
- Refresh tokens stored as **SHA-256 hash** in `refresh_tokens` table (not raw)
- Rate limiting: **5 requests/minute per IP** applied only to `/api/auth/**`
- Admin authorization uses `@PreAuthorize("hasRole('ADMIN')")` at the **service layer**, not controller layer
- Public routes: `/api/auth/**`, `/api/webhooks/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/actuator/health`, `/h2-console/**`

### Database & Migrations
- **Dev**: H2 in-memory. H2 URL must include `MODE=PostgreSQL;NON_KEYWORDS=VALUE,MONTH` for compatibility.
- **Prod**: PostgreSQL 15 on port 5432.
- Flyway migrations: `V1–V11` schema, `V12` seeds admin user, `V13` seeds demo data.
- **Critical**: All seed UUIDs must use only hex characters (`0–9`, `a–f`). Prefixes like `s`, `pl`, `ll`, `pt` are invalid and cause `Data conversion error` at runtime when Hibernate calls `UUID.fromString()`.
- `PoolAccount` uses `Long` id (singleton, id=1). Every other entity uses `UUID`.

### Entity Relationships
```
User ──< CreditCard ──< CardStatement ──< PaymentTransaction
                                      ──< MandatePull
User ──< PoolLedger (deposits)
User ──< CashbackLedger
PoolAccount (singleton) ──< BondInvestment
                        ──< PoolLiquidityLog
```

### MapStruct Mappers
Mappers live in `com.flowpay.mapper` and are Spring beans (`defaultComponentModel=spring` set in `pom.xml`). Boolean fields backed by Lombok `isX()` getters require explicit `@Mapping`: e.g. `@Mapping(target = "isActive", source = "active")` in `CardMapper`.

### Scheduled Jobs
Seven `@Scheduled` jobs drive all automated business logic. They run daily/monthly and interact with services directly — not via HTTP. `MandatePullScheduler.processPull(MandatePull)` is intentionally `public` so it can be triggered from tests or webhooks.

### Key Service Conventions
- Always use `userService.findById()` (throws `ResourceNotFoundException`) — never call `userRepository.findById()` directly from other services.
- `PaymentService.payBill(CardStatement)` takes one argument; it fetches the pool internally via `getPoolWithLock()`.
- `PoolAccountRepository.findByIdWithLock()` uses `@Lock(PESSIMISTIC_WRITE)` — always call this when modifying pool balances.
- Mandate retry logic: `retryCount >= 2` → mark FAILED + send email; otherwise reschedule +1 day.
- `NotificationService` swallows mail errors silently (designed for resilience in dev where no SMTP exists).

### Testing
- **Unit tests** (`src/test/.../service/`): `@ExtendWith(MockitoExtension.class)`, mock all dependencies with `@Mock`, use `@InjectMocks` on the class under test.
- **Integration tests** (`src/test/.../integration/`): `@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("dev")` — spins up the full context against H2.
