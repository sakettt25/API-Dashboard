# Reactive API Monitoring Dashboard — Architecture & Implementation Plan

## 1. High-Level Architecture

```mermaid
graph TB
    subgraph Client["Client Layer"]
        FE["Frontend / Postman"]
        WS_CLIENT["WebSocket Client"]
    end

    subgraph Gateway["API Layer (WebFlux)"]
        AUTH_CTRL["AuthController"]
        API_CTRL["MonitoredApiController"]
        HIST_CTRL["HistoryController"]
        NOTIF_CTRL["NotificationController"]
        WS_HANDLER["WebSocketHandler"]
    end

    subgraph Security["Security Layer"]
        JWT_FILTER["JwtAuthenticationWebFilter"]
        JWT_UTIL["JwtUtil"]
        RUDS["ReactiveUserDetailsService"]
    end

    subgraph Service["Service Layer"]
        AUTH_SVC["AuthService"]
        API_SVC["MonitoredApiService"]
        MON_SVC["MonitoringService"]
        NOTIF_SVC["NotificationService"]
        JOB_SVC["JobService"]
        WC_SVC["WebClientService"]
    end

    subgraph Jobs["Background Jobs"]
        JOBRUNR["JobRunr Engine"]
        RECURRING["Recurring Jobs (per API)"]
    end

    subgraph Persistence["Data Layer (R2DBC)"]
        USER_REPO["UserRepository"]
        API_REPO["MonitoredApiRepository"]
        HIST_REPO["ApiCheckHistoryRepository"]
        NOTIF_REPO["NotificationRepository"]
        PG[(PostgreSQL)]
    end

    FE --> AUTH_CTRL & API_CTRL & HIST_CTRL & NOTIF_CTRL
    WS_CLIENT <--> WS_HANDLER
    AUTH_CTRL --> AUTH_SVC --> RUDS --> USER_REPO
    API_CTRL --> API_SVC --> API_REPO
    API_SVC --> JOB_SVC --> JOBRUNR --> RECURRING
    RECURRING --> MON_SVC --> WC_SVC
    MON_SVC --> HIST_REPO
    MON_SVC --> NOTIF_SVC --> NOTIF_REPO
    NOTIF_SVC --> WS_HANDLER
    HIST_CTRL --> HIST_REPO
    NOTIF_CTRL --> NOTIF_SVC

    JWT_FILTER -.->|intercepts| Gateway
    USER_REPO & API_REPO & HIST_REPO & NOTIF_REPO --> PG
```

---

## 2. Architecture Explanation & Key Tradeoffs

### 2.1 Why WebFlux + R2DBC?

Spring WebFlux uses **non-blocking I/O on Netty**. Combined with R2DBC (a reactive database driver), every request from HTTP receipt → DB query → HTTP response is fully non-blocking. This means a single thread can handle thousands of concurrent connections — ideal for a monitoring dashboard that will be polling many APIs simultaneously.

**Tradeoff:** R2DBC is less mature than JDBC. No lazy loading, no `@Transactional` cascading like JPA. We use flat entities with manual foreign keys (`userId`, `apiId`) instead of JPA relationships.

### 2.2 Why JobRunr instead of `@Scheduled`?

| Feature | `@Scheduled` | JobRunr |
|---|---|---|
| Per-API intervals | ❌ All share one cron | ✅ Each API gets its own recurring job |
| Persistence | ❌ Lost on restart | ✅ Jobs survive restarts (stored in DB) |
| Dashboard | ❌ None | ✅ Built-in web UI |
| Scalability | ❌ Single node | ✅ Distributed workers |

**Tradeoff:** JobRunr uses **JDBC** internally (not R2DBC). We need a parallel JDBC `DataSource` for JobRunr alongside R2DBC for our app. This is the one place we accept a blocking layer, but it's isolated to JobRunr's own thread pool and never touches the Netty event loop.

### 2.3 Why WebSocket over SSE?

For this dashboard, notifications flow **server → client** (SSE would suffice), but WebSocket gives us:
- Bidirectional capability for future features (e.g., client requesting on-demand checks)
- Better browser/framework support for real-time dashboards
- Consistent protocol for the frontend

**Tradeoff:** Slightly more setup than SSE, but far more flexible.

### 2.4 JWT + Reactive Security

We use **stateless JWT authentication**. No sessions. Every request carries a `Bearer` token. The reactive security chain works via:

```
Request → JwtAuthenticationWebFilter → extract token → validate → set SecurityContext → Controller
```

The `ReactiveUserDetailsService` loads users from R2DBC non-blockingly.

### 2.5 Clean Architecture Workflow

```mermaid
sequenceDiagram
    participant C as Client
    participant CTRL as Controller
    participant SVC as Service
    participant REPO as Repository
    participant DB as PostgreSQL

    C->>CTRL: HTTP Request (DTO)
    CTRL->>SVC: Pass DTO
    SVC->>SVC: Business Logic + Validation
    SVC->>REPO: Entity operation
    REPO->>DB: R2DBC Query
    DB-->>REPO: Rows
    REPO-->>SVC: Entity
    SVC->>SVC: Entity → Response DTO
    SVC-->>CTRL: Mono/Flux of DTO
    CTRL-->>C: HTTP Response (DTO)
```

**Rule**: Controllers never see entities. Services never return entities. DTOs are the only contract.

---

## 3. Database Schema (R2DBC — No JPA)

Since R2DBC doesn't support auto DDL, we create tables manually via `schema.sql`:

```sql
-- Users
CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Monitored APIs
CREATE TABLE IF NOT EXISTS monitored_apis (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users(id),
    name              VARCHAR(100) NOT NULL,
    url               VARCHAR(500) NOT NULL,
    method            VARCHAR(10)  NOT NULL DEFAULT 'GET',
    expected_status   INT          NOT NULL DEFAULT 200,
    timeout_seconds   INT          NOT NULL DEFAULT 5,
    interval_minutes  INT          NOT NULL DEFAULT 5,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    current_status    VARCHAR(10)  NOT NULL DEFAULT 'UNKNOWN',
    created_at        TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Check History
CREATE TABLE IF NOT EXISTS api_check_history (
    id             BIGSERIAL PRIMARY KEY,
    api_id         BIGINT       NOT NULL REFERENCES monitored_apis(id),
    status_code    INT,
    response_time  BIGINT,
    success        BOOLEAN      NOT NULL,
    error_message  VARCHAR(500),
    checked_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Notifications
CREATE TABLE IF NOT EXISTS notifications (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    message     VARCHAR(500) NOT NULL,
    read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);
```

---

## 4. Final Package Structure

```
src/main/java/com/apimonitor/
├── ApiMonitorApplication.java
├── config/
│   ├── R2dbcConfig.java
│   ├── WebClientConfig.java
│   ├── JobRunrConfig.java
│   └── WebSocketConfig.java
├── security/
│   ├── SecurityConfig.java
│   ├── JwtUtil.java
│   ├── JwtAuthenticationWebFilter.java
│   └── CustomReactiveUserDetailsService.java
├── auth/
│   ├── AuthController.java
│   ├── AuthService.java
│   ├── dto/
│   │   ├── LoginRequest.java
│   │   ├── RegisterRequest.java
│   │   └── AuthResponse.java
├── user/
│   ├── User.java                    (entity)
│   ├── UserRepository.java
│   └── UserMapper.java
├── api/
│   ├── controller/
│   │   └── MonitoredApiController.java
│   ├── service/
│   │   └── MonitoredApiService.java
│   ├── repository/
│   │   └── MonitoredApiRepository.java
│   ├── entity/
│   │   └── MonitoredApi.java
│   ├── dto/
│   │   ├── CreateApiRequest.java
│   │   ├── UpdateApiRequest.java
│   │   ├── ApiResponse.java
│   │   └── ApiStatusResponse.java
│   └── mapper/
│       └── MonitoredApiMapper.java
├── monitoring/
│   ├── MonitoringService.java
│   ├── JobService.java
│   └── WebClientService.java
├── history/
│   ├── controller/
│   │   └── HistoryController.java
│   ├── entity/
│   │   └── ApiCheckHistory.java
│   ├── repository/
│   │   └── ApiCheckHistoryRepository.java
│   └── dto/
│       └── HistoryResponse.java
├── notification/
│   ├── controller/
│   │   └── NotificationController.java
│   ├── service/
│   │   └── NotificationService.java
│   ├── entity/
│   │   └── Notification.java
│   ├── repository/
│   │   └── NotificationRepository.java
│   └── dto/
│       └── NotificationResponse.java
├── websocket/
│   └── NotificationWebSocketHandler.java
└── exception/
    ├── GlobalExceptionHandler.java
    ├── ApiNotFoundException.java
    ├── UserAlreadyExistsException.java
    └── ErrorResponse.java
```

---

## 5. Incremental Implementation Phases

We will build module-by-module, testing each before moving on.

### Phase 1: Project Bootstrap & Configuration
> **Files:** `ApiMonitorApplication.java`, `application.yml`, `schema.sql`, updated `pom.xml`

- Restructure project from `org.example` → `com.apimonitor`
- Add all missing dependencies (JJWT, JobRunr, Jackson)
- Configure R2DBC connection to PostgreSQL
- Configure JDBC DataSource for JobRunr
- Add `schema.sql` for auto table creation
- Verify app starts and connects to DB

### Phase 2: User Entity & Auth Module
> **Files:** `User.java`, `UserRepository.java`, `AuthService.java`, `AuthController.java`, Auth DTOs

- User entity with R2DBC annotations
- `UserRepository` extending `ReactiveCrudRepository`
- Registration (BCrypt password hashing)
- Login (validate credentials, return JWT)

### Phase 3: Security — JWT + Reactive Spring Security
> **Files:** `JwtUtil.java`, `JwtAuthenticationWebFilter.java`, `SecurityConfig.java`, `CustomReactiveUserDetailsService.java`

- JWT generation & validation using JJWT
- Custom `WebFilter` to extract and validate tokens
- `SecurityWebFilterChain` configuration
- Public paths: `/api/auth/**`, `/actuator/**`
- All other paths: authenticated

### Phase 4: MonitoredApi CRUD Module
> **Files:** Entity, Repository, Service, Controller, DTOs, Mapper

- Full CRUD for monitored APIs (scoped to authenticated user)
- Validation (`@Valid` on DTOs)
- Enable/Disable toggle endpoint

### Phase 5: Monitoring Engine
> **Files:** `WebClientService.java`, `MonitoringService.java`, `JobService.java`, `JobRunrConfig.java`, `ApiCheckHistory.java`, `ApiCheckHistoryRepository.java`

- `WebClientService`: makes HTTP calls with configurable timeout
- `MonitoringService`: orchestrates a single check (call API → measure → save history → detect state change)
- `JobService`: creates/updates/deletes JobRunr recurring jobs per API
- Integrate with Phase 4 — when API is created/updated/toggled, jobs are synced

### Phase 6: Notification System
> **Files:** `NotificationService.java`, `Notification.java`, `NotificationRepository.java`, `NotificationController.java`, DTOs

- Create notifications on state transitions (UP→DOWN, DOWN→UP)
- REST endpoints: list notifications, mark as read, mark all read
- Scoped to authenticated user

### Phase 7: WebSocket Real-Time Updates
> **Files:** `NotificationWebSocketHandler.java`, `WebSocketConfig.java`

- WebSocket endpoint at `/ws/notifications`
- When a notification is created, push it to the connected user's WebSocket session
- Session management (track connected users by userId)

### Phase 8: Global Exception Handling & Polish
> **Files:** `GlobalExceptionHandler.java`, custom exceptions, `ErrorResponse.java`

- `@ControllerAdvice` for unified error responses
- Custom exceptions: `ApiNotFoundException`, `UserAlreadyExistsException`, etc.
- Consistent error response format
- Final testing & cleanup

---

## 6. Request/Response Flow Example

Here's the end-to-end flow when a monitoring check runs:

```mermaid
sequenceDiagram
    participant JR as JobRunr
    participant MS as MonitoringService
    participant WCS as WebClientService
    participant API as External API
    participant HR as HistoryRepository
    participant AR as ApiRepository
    participant NS as NotificationService
    participant WS as WebSocketHandler

    JR->>MS: executeCheck(apiId)
    MS->>AR: findById(apiId)
    AR-->>MS: MonitoredApi entity
    MS->>WCS: callApi(url, method, timeout)
    WCS->>API: HTTP GET https://api.github.com
    API-->>WCS: 200 OK (145ms)
    WCS-->>MS: CheckResult(200, 145ms, true)
    MS->>HR: save(ApiCheckHistory)
    
    alt Status changed (e.g. DOWN → UP)
        MS->>AR: update currentStatus = "UP"
        MS->>NS: notifyStateChange(userId, apiName, DOWN→UP)
        NS->>NS: save Notification entity
        NS->>WS: push to user's WebSocket session
        WS-->>WS: Send JSON to client
    end
```

---

## 7. User Review Required

> [!IMPORTANT]
> **PostgreSQL Setup**: This plan assumes you have a PostgreSQL instance running locally (default port 5432). Do you have PostgreSQL installed, or should we include a `docker-compose.yml` to spin it up?

> [!IMPORTANT]
> **JobRunr Dashboard**: JobRunr provides a built-in dashboard (typically on port 8000). Should we enable it? It's useful for development but should be disabled/secured in production.

## 8. Open Questions

> [!IMPORTANT]
> **Base package name**: The current project uses `org.example`. The plan restructures to `com.apimonitor`. Is this acceptable, or do you have a preferred group/package name?

> [!IMPORTANT]
> **Refresh Tokens**: Should we implement refresh token rotation (access token + refresh token), or is a simple single JWT with a long expiry sufficient for now?

> [!IMPORTANT]
> **Uptime Calculation**: Should uptime percentage be calculated on-the-fly from history (accurate but slower), or maintained as a running aggregate on the `MonitoredApi` entity (fast but requires careful updates)?

---

## 9. Verification Plan

### Automated Tests
- Compile and start the application after each phase: `mvn spring-boot:run`
- Test auth endpoints via `curl` / Postman
- Verify JobRunr recurring jobs appear in the dashboard
- Verify WebSocket connections via browser console / `wscat`

### Manual Verification
- Register a user → Login → Get JWT
- Add an API (e.g., `https://api.github.com`) → Verify recurring job created
- Wait for monitoring interval → Verify history records created
- Stop a monitored API (point to invalid URL) → Verify DOWN notification
- Fix URL → Verify UP notification
- Check WebSocket receives real-time notifications
