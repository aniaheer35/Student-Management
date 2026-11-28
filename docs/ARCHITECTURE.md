# CampusFlow — System Architecture

## 1. High-Level Layered Architecture

CampusFlow is built as a clean, well-structured **modular monolith** pairing a **React + TypeScript** single-page application with a **Java 21 / Spring Boot 4.1.1** REST backend and a **MySQL 8** relational database managed via **Flyway** migrations.

```mermaid
flowchart TB
    Browser["React 18 + TypeScript + Vite SPA<br/>(Tailwind CSS, React Query, Axios, Recharts, TanStack Table)"]
    Proxy["Vite Dev Proxy (/api -> :8081) / CORS"]
    Security["Spring Security Filter Chains<br/>Order 1: /api/v1/** (HttpOnly Session Cookie + CSRF)<br/>Order 2: Lab Compatibility (/hello, /students, /courses HTTP Basic)"]
    Controllers["REST Controllers<br/>(HelloController + /api/v1/* Controllers)"]
    Services["Service Layer<br/>(@Transactional, RBAC Ownership Checks, Audit Logging)"]
    Repos["Spring Data JPA Repositories & Specifications"]
    DB[("MySQL 8 (studentdb)<br/>Managed by Flyway V1–V2")]

    Browser --> Proxy --> Security --> Controllers --> Services --> Repos --> DB
```

## 2. Dual Security Filter Chain Strategy

To preserve 100% compatibility with **Enterprise Java Lab Experiments 1–9** without weakening the web portal's security:

1. **Chain 1 (`@Order(1)`, `/api/v1/**`)**:
   - Stateful HttpOnly cookie session (`CAMPUSFLOW_SESSION`, `SameSite=Lax`, session fixation protection).
   - Double-submit SPA CSRF protection (`XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header).
   - BCrypt password hashing (`CustomUserDetailsService` reading `users` & `roles`).
   - Sliding-window brute-force login limiter (`LoginRateLimiter`) returning `429 Too Many Requests`.
   - Method-level `@PreAuthorize` + service-layer ownership checks (students see only their own records; faculty manage only assigned courses).
   - JSON `401`/`403` entry points (never triggers browser Basic Auth popups).

2. **Chain 2 (`@Order(2)`, legacy lab routes & OpenAPI)**:
   - Preserves `GET /hello` (`permitAll`) and HTTP Basic Authentication on `/student`, `/students/**`, `/courses` when `campusflow.lab.basic-auth.enabled=true`.
   - Exposes interactive Swagger UI at `/swagger-ui.html`.

## 3. Backend Package Organization

```text
src/main/java/com/example/ucs067/studentmanagement/
├── StudentManagementApplication.java
├── Student.java / Course.java          # Preserved Lab Experiments 1–9 Entities
├── config/                             # SecurityConfig, OpenApiConfig, DemoDataSeeder
├── controller/                         # HelloController + 17 /api/v1/* REST Controllers
├── dto/request/ & dto/response/        # Immutable Java 21 record DTOs + ApiResponse<T>
├── entity/                             # 17 JPA entities for CampusFlow modules
├── enums/                              # Typed domain enums
├── exception/                          # GlobalExceptionHandler & typed HTTP exceptions
├── repository/                         # 19 Spring Data JPA repositories
├── security/                           # CustomUserDetailsService, SecurityUtils, LoginRateLimiter
├── service/                            # Transactional business logic & CSV exports
├── specification/                      # Dynamic JPA Specifications (StudentSpecifications)
└── util/                               # CsvUtils (CWE-1236 formula injection safe)
```
