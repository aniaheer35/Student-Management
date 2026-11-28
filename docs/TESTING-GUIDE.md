# CampusFlow — Testing Guide

## 1. Backend Automated Tests (JUnit 5 + MockMvc + H2 + Flyway)

Tests use `src/test/resources/application-test.properties` (`@ActiveProfiles("test")`) with an isolated in-memory H2 database in MySQL mode, so your local MySQL `studentdb` data is never modified.

```powershell
.\mvnw.cmd test
```

### Coverage
- **`StudentManagementApplicationTests`**: Preserved Lab Experiments 1–9 verification (`contextLoads`, `GET /hello`, `401` Basic Auth guard, `400` validation flat map).
- **`CampusFlowIntegrationTests`**:
  - Legacy lab CRUD & `Student–Course` `@OneToMany` compatibility + pagination.
  - `/api/v1/**` session cookie auth rejection (`401`) without Basic Auth browser popups.
  - RBAC & student ownership enforcement (student cannot access another student's profile or admin routes).
  - End-to-end academic workflow: department creation, course creation, enrollment duplicate & capacity checks (`409 Conflict`), attendance marking, exam marks bounds validation (`400 Bad Request`), timetable conflict detection (`409 Conflict`), `BigDecimal` fee payments & overpayment rejection, and CWE-1236 CSV formula sanitization.

## 2. Frontend Automated Tests & Production Build

```powershell
cd frontend
npm test
npm run build
```

## 3. Swagger UI & API Verification

With the backend running on port 8081:
- Visit **http://localhost:8081/swagger-ui.html** to inspect and test endpoints interactively.
