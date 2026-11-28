# CampusFlow — Security Architecture & Controls

## Implemented Security Controls

1. **Authentication & Session Management:**
   - Passwords hashed with **BCrypt** (`BCryptPasswordEncoder`).
   - Web portal uses stateful **HttpOnly** session cookie (`CAMPUSFLOW_SESSION`) with `SameSite=Lax` and session fixation migration (`migrateSession`).
   - No passwords or long-lived tokens are stored in browser `localStorage`.
2. **CSRF & CORS Protection:**
   - SPA CSRF protection via `CookieCsrfTokenRepository` (`XSRF-TOKEN` + `X-XSRF-TOKEN` header) with `SpaCsrfTokenRequestHandler`.
   - CORS restricted explicitly to configured frontend origins (`http://localhost:5173`, `http://127.0.0.1:5173`).
3. **Brute-Force Mitigation:**
   - `LoginRateLimiter` tracks failed login attempts per `(IP, username)` over a 5-minute sliding window and blocks after 10 failures with `429 Too Many Requests`.
4. **Role-Based Access Control (RBAC) & Ownership Enforcement:**
   - Method-level `@PreAuthorize` guards across all `/api/v1/**` controllers.
   - Service-layer ownership validation: students can only read their own profiles, enrollments, attendance, grades, and fees; faculty can only record attendance/marks for courses assigned to them; the last active administrator cannot be deactivated or demoted.
5. **Data & Export Safety:**
   - Parameterized JPA/JPQL queries prevent SQL injection.
   - Request DTOs prevent mass assignment and never expose password hashes.
   - `GlobalExceptionHandler` suppresses internal stack traces from API responses.
   - `CsvUtils.escapeCell` neutralizes spreadsheet formula injection (`=`, `+`, `-`, `@`, tab, CR).
6. **Secrets Hygiene:**
   - Real MySQL credentials live in git-ignored `application-local.properties` or environment variables; `.env.example` provides safe templates.

> **Production Note:** Hosting CampusFlow in production would additionally require HTTPS/TLS (`server.servlet.session.cookie.secure=true`), reverse-proxy rate limiting, automated secret rotation, and centralized log monitoring.
