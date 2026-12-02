# 05 · System Architecture

## 1. High-level architecture

```mermaid
flowchart LR
    U[User's browser] -->|HTTPS| V[Vercel<br/>React SPA<br/>static files]
    U -->|HTTPS JSON<br/>/api/v1/*| R[Render<br/>Docker container<br/>Spring Boot API]
    R -->|JDBC over SSL| N[(Neon<br/>PostgreSQL 16)]
    M[UptimeRobot] -->|GET /actuator/health<br/>every 5 min| R
    G[GitHub repo] -->|push to main| V
    G -->|push to main| R
    G -->|push / PR| CI[GitHub Actions<br/>build + test]
```

| Tier | Technology | Hosted on | Responsibility |
|---|---|---|---|
| Presentation | React + Vite + Tailwind | Vercel | UI, routing, form validation, calling the API |
| Application | Spring Boot 3 (Java 21) | Render (Docker) | Business rules, workflow, validation, persistence, API docs |
| Data | PostgreSQL 16 | Neon | Durable storage, constraints, indexes |
| Monitoring | UptimeRobot | SaaS | Uptime alerts and keeping the free instance warm |
| CI | GitHub Actions | GitHub | Build and test on every push and pull request |

The frontend is a static bundle and calls the backend directly, so CORS must allow the Vercel domain.

---

## 2. Backend layered architecture

```mermaid
flowchart TB
    C[Controller<br/>HTTP, routing, @Valid, status codes] --> S[Service<br/>business rules, workflow,<br/>@Transactional]
    S --> R[Repository<br/>Spring Data JPA]
    R --> DB[(PostgreSQL)]
    S --> MP[Mapper<br/>MapStruct: Entity ⇄ DTO]
    C -.->|DTOs only| S
    EH[GlobalExceptionHandler<br/>@RestControllerAdvice] -.->|catches exceptions from all layers| C
```

| Layer | Knows about | Must not |
|---|---|---|
| **Controller** | HTTP, request/response DTOs, `@Valid`, `CurrentUser` | Contain business rules, touch repositories, return entities |
| **Service** | Entities, repositories, mappers, rules, transactions | Know about HTTP (`HttpServletRequest`, `ResponseEntity`) |
| **Repository** | Entities, JPA queries, specifications | Contain business rules |
| **Mapper** | Entity ⇄ DTO conversion | Call repositories or contain rules |
| **DTO** | Plain data (Java `record`s) + validation annotations | Contain JPA annotations |

### Why this matters
- **Testability:** services can be unit-tested with mocked repositories.
- **Safety:** DTOs control exactly what is accepted and exposed. A client cannot set `status` or `createdBy` by sending extra JSON fields, and lazy-loaded relations never leak into JSON.
- **Changeability:** when JWT arrives in Project 2, only how `CurrentUser` is resolved changes.

---

## 3. Request flow example: resolving a complaint

```mermaid
sequenceDiagram
    autonumber
    participant FE as React (Axios)
    participant F as CurrentUserResolver
    participant C as ComplaintController
    participant S as ComplaintService
    participant WF as ComplaintStatus (enum rules)
    participant CR as ComplaintRepository
    participant HR as ComplaintHistoryRepository
    participant DB as PostgreSQL

    FE->>C: PATCH /api/v1/complaints/42/status<br/>X-User-Id: 2 {status: RESOLVED, note}
    C->>F: resolve X-User-Id
    F-->>C: CurrentUser(id=2, role=STAFF)
    C->>C: @Valid StatusChangeRequest
    C->>S: changeStatus(42, request, currentUser)
    S->>CR: findById(42)
    CR->>DB: SELECT
    S->>S: check visibility + actor permission
    S->>WF: IN_PROGRESS.canTransitionTo(RESOLVED)?
    WF-->>S: true
    S->>S: require note, set resolvedAt
    S->>HR: save(history entry)
    Note over S,DB: Both writes commit in ONE transaction
    S-->>C: ComplaintResponse (via MapStruct)
    C-->>FE: 200 OK + JSON
```

If any rule fails, the service throws a custom exception (e.g. `InvalidStatusTransitionException`) and `GlobalExceptionHandler` converts it into the standard error JSON with the right HTTP status.

---

## 4. Backend package structure

Packaging is **by feature** (each feature has its own controller, service, repository, DTOs and mapper). Shared code lives in `common`. This keeps related files together and scales better than one huge `controller/` folder.

```
backend/
├── Dockerfile
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/campusfix/
    │   │   ├── CampusFixApplication.java
    │   │   │
    │   │   ├── common/
    │   │   │   ├── config/
    │   │   │   │   ├── CorsConfig.java              # allowed origins from env
    │   │   │   │   ├── OpenApiConfig.java           # title, version, X-User-Id header
    │   │   │   │   └── WebConfig.java               # registers CurrentUserArgumentResolver
    │   │   │   ├── entity/
    │   │   │   │   └── BaseEntity.java              # createdAt, updatedAt (@MappedSuperclass)
    │   │   │   ├── dto/
    │   │   │   │   ├── PageResponse.java
    │   │   │   │   └── ErrorResponse.java           # + FieldError record
    │   │   │   ├── exception/
    │   │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   │   ├── ErrorCode.java               # enum: VALIDATION_FAILED, NOT_FOUND, ...
    │   │   │   │   ├── ApiException.java            # base: holds ErrorCode + HttpStatus
    │   │   │   │   ├── ResourceNotFoundException.java
    │   │   │   │   ├── DuplicateResourceException.java
    │   │   │   │   ├── BadRequestException.java
    │   │   │   │   ├── ForbiddenException.java
    │   │   │   │   ├── UnauthorizedException.java
    │   │   │   │   ├── ResourceInUseException.java
    │   │   │   │   └── InvalidStatusTransitionException.java
    │   │   │   ├── security/                        # temporary demo identity
    │   │   │   │   ├── CurrentUser.java             # record(id, fullName, role)
    │   │   │   │   ├── ActingUser.java              # @ActingUser parameter annotation
    │   │   │   │   └── CurrentUserArgumentResolver.java
    │   │   │   └── seed/
    │   │   │       └── DataSeeder.java              # @ConditionalOnProperty app.seed.enabled
    │   │   │
    │   │   ├── user/
    │   │   │   ├── User.java  Role.java
    │   │   │   ├── UserRepository.java
    │   │   │   ├── UserService.java
    │   │   │   ├── UserController.java
    │   │   │   ├── UserMapper.java
    │   │   │   └── dto/  UserRequest.java  UserResponse.java  UserSummary.java
    │   │   │
    │   │   ├── department/
    │   │   │   ├── Department.java  DepartmentRepository.java  DepartmentService.java
    │   │   │   ├── DepartmentController.java  DepartmentMapper.java
    │   │   │   └── dto/  DepartmentRequest.java  DepartmentResponse.java
    │   │   │
    │   │   ├── category/
    │   │   │   ├── Category.java  CategoryRepository.java  CategoryService.java
    │   │   │   ├── CategoryController.java  CategoryMapper.java
    │   │   │   └── dto/  CategoryRequest.java  CategoryResponse.java
    │   │   │
    │   │   ├── complaint/
    │   │   │   ├── Complaint.java
    │   │   │   ├── ComplaintStatus.java             # enum + canTransitionTo()
    │   │   │   ├── Priority.java
    │   │   │   ├── ComplaintAction.java             # EDIT, ASSIGN, START, RESOLVE, ...
    │   │   │   ├── ComplaintRepository.java         # + JpaSpecificationExecutor
    │   │   │   ├── ComplaintSpecifications.java     # filters: status, priority, q, scope
    │   │   │   ├── ComplaintService.java
    │   │   │   ├── ComplaintPermissions.java        # who may do what → allowedActions
    │   │   │   ├── ComplaintController.java
    │   │   │   ├── ComplaintMapper.java
    │   │   │   ├── history/
    │   │   │   │   ├── ComplaintHistory.java  HistoryAction.java
    │   │   │   │   ├── ComplaintHistoryRepository.java
    │   │   │   │   └── ComplaintHistoryMapper.java
    │   │   │   └── dto/
    │   │   │       ├── ComplaintCreateRequest.java
    │   │   │       ├── ComplaintUpdateRequest.java
    │   │   │       ├── AssignRequest.java
    │   │   │       ├── StatusChangeRequest.java
    │   │   │       ├── ComplaintFilter.java
    │   │   │       ├── ComplaintResponse.java
    │   │   │       ├── ComplaintListItem.java
    │   │   │       └── HistoryResponse.java
    │   │   │
    │   │   └── dashboard/
    │   │       ├── DashboardController.java
    │   │       ├── DashboardService.java
    │   │       └── dto/ DashboardSummary.java
    │   │
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       └── application-prod.yml
    │
    └── test/java/com/campusfix/
        ├── complaint/
        │   ├── ComplaintStatusTest.java             # pure unit test of transitions
        │   ├── ComplaintServiceTest.java            # Mockito
        │   └── ComplaintControllerIT.java           # @SpringBootTest + MockMvc
        ├── user/ UserServiceTest.java
        └── common/ GlobalExceptionHandlerTest.java
```

### Key classes

**`ComplaintStatus`** keeps the lifecycle in one place:

```java
public enum ComplaintStatus {
    OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED, REJECTED;

    private static final Map<ComplaintStatus, Set<ComplaintStatus>> ALLOWED = Map.of(
        OPEN,        Set.of(ASSIGNED, REJECTED),
        ASSIGNED,    Set.of(IN_PROGRESS, REJECTED),
        IN_PROGRESS, Set.of(RESOLVED),
        RESOLVED,    Set.of(CLOSED, IN_PROGRESS),
        CLOSED,      Set.of(),
        REJECTED,    Set.of()
    );

    public boolean canTransitionTo(ComplaintStatus target) {
        return ALLOWED.get(this).contains(target);
    }

    public boolean isTerminal() {
        return ALLOWED.get(this).isEmpty();
    }
}
```

**Demo identity:** a custom `HandlerMethodArgumentResolver` reads `X-User-Id`, loads the active user and injects a `CurrentUser` into controller methods:

```java
@PatchMapping("/{id}/status")
public ComplaintResponse changeStatus(@PathVariable Long id,
                                      @Valid @RequestBody StatusChangeRequest request,
                                      @ActingUser CurrentUser user) {
    return complaintService.changeStatus(id, request, user);
}
```

In Project 2 only the resolver changes (it will read the JWT instead), so controllers and services stay the same.

**DTOs are Java records** with Bean Validation:

```java
public record ComplaintCreateRequest(
    @NotBlank @Size(min = 5, max = 120) String title,
    @NotBlank @Size(min = 10, max = 2000) String description,
    @NotBlank @Size(min = 2, max = 120) String location,
    @NotNull Priority priority,
    @NotNull Long categoryId,
    @NotNull Long departmentId
) {}
```

**MapStruct mappers** are generated at compile time:

```java
@Mapper(componentModel = "spring")
public interface ComplaintMapper {
    @Mapping(target = "categoryName",   source = "category.name")
    @Mapping(target = "departmentCode", source = "department.code")
    @Mapping(target = "createdByName",  source = "createdBy.fullName")
    @Mapping(target = "assignedToName", source = "assignedTo.fullName")
    ComplaintListItem toListItem(Complaint complaint);
}
```

> **Lombok + MapStruct together:** add `lombok-mapstruct-binding` to the annotation processor path in `pom.xml`, and list Lombok **before** MapStruct, otherwise MapStruct cannot see Lombok's getters.

---

## 5. Dependencies (`pom.xml`)

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-web` | REST controllers, Jackson |
| `spring-boot-starter-data-jpa` | JPA / Hibernate, repositories |
| `spring-boot-starter-validation` | Bean Validation (`@NotBlank`, `@Size`, ...) |
| `spring-boot-starter-actuator` | `/actuator/health` |
| `postgresql` (runtime) | JDBC driver |
| `springdoc-openapi-starter-webmvc-ui` | Swagger UI + OpenAPI JSON |
| `lombok` (provided) | Boilerplate reduction on entities |
| `mapstruct` + `mapstruct-processor` | DTO mapping |
| `lombok-mapstruct-binding` | Makes Lombok and MapStruct work together |
| `spring-boot-starter-test` (test) | JUnit 5, Mockito, AssertJ, MockMvc |
| `h2` (test) *or* Testcontainers | Database for integration tests. H2 is simpler; Testcontainers is closer to production (stretch goal) |

Use the **Spring Initializr** with Java 21, Maven, Spring Boot 3.x (latest stable), group `com.campusfix`, artifact `campusfix-backend`.

---

## 6. Configuration and profiles

Three files. Shared settings live in `application.yml`; profile files override.

**`application.yml`**
```yaml
spring:
  application:
    name: campusfix
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    open-in-view: false
    properties:
      hibernate:
        jdbc.time_zone: UTC

server:
  port: ${PORT:8080}

app:
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}
  seed:
    enabled: ${SEED_ENABLED:false}

management:
  endpoints:
    web:
      exposure:
        include: health,info

springdoc:
  swagger-ui:
    path: /swagger-ui.html
```

**`application-dev.yml`**
```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/campusfix}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate.format_sql: true

app:
  seed:
    enabled: true

logging:
  level:
    com.campusfix: DEBUG
```

**`application-prod.yml`**
```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: update      # move to 'validate' + Flyway as the first upgrade
    show-sql: false

logging:
  level:
    root: INFO
    com.campusfix: INFO
```

| Env variable | Required in prod | Example |
|---|:---:|---|
| `SPRING_PROFILES_ACTIVE` | ✅ | `prod` |
| `DB_URL` | ✅ | `jdbc:postgresql://ep-xxx.region.aws.neon.tech/campusfix?sslmode=require` |
| `DB_USERNAME` | ✅ | `campusfix_owner` |
| `DB_PASSWORD` | ✅ | *(secret)* |
| `CORS_ALLOWED_ORIGINS` | ✅ | `https://campusfix.vercel.app` (comma-separated for several) |
| `SEED_ENABLED` | optional | `true` for the first deploy so the live demo has data |
| `PORT` | set by Render | `10000` |

`spring.jpa.open-in-view: false` is set deliberately: it forces all lazy loading to happen inside service transactions, which avoids hidden queries during JSON serialisation.

---

## 7. Cross-cutting concerns

| Concern | Approach |
|---|---|
| Validation | `@Valid` on request DTOs; business validation in services |
| Errors | Custom exceptions → `GlobalExceptionHandler` → `ErrorResponse` |
| Transactions | `@Transactional` on service write methods; `@Transactional(readOnly = true)` on reads |
| Logging | SLF4J via Lombok `@Slf4j`; `WARN` for 4xx business errors, `ERROR` with stack trace for 500s |
| CORS | `CorsConfig` reads `app.cors.allowed-origins`; allows `GET, POST, PUT, PATCH, DELETE, OPTIONS` and the `X-User-Id` header |
| API docs | springdoc; `OpenApiConfig` adds `X-User-Id` as a global header parameter so it can be filled in Swagger UI |
| Time | `Instant` everywhere, UTC in the DB, formatted to local time only in the frontend |

---

## 8. Testing strategy

| Level | Tool | What to test | Example |
|---|---|---|---|
| Unit | JUnit 5 | Pure logic | Every allowed and forbidden transition in `ComplaintStatus` |
| Service | JUnit 5 + Mockito | Rules, permissions, history writing | Staff who is not the assignee gets `ForbiddenException` |
| Web / integration | `@SpringBootTest` + MockMvc | JSON shape, status codes, validation, error format | `POST /complaints` with empty title → `400` with `fieldErrors` |
| Manual / demo | Swagger UI, browser | End-to-end flow | Submit → assign → start → resolve → close |

Target: all service methods of `ComplaintService` covered; at least one test per endpoint.
