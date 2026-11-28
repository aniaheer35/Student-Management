# CampusFlow — 55 Project-Specific Viva & Interview Questions

### Section A: Original Enterprise Java Lab Experiments (1–9)

1. **What does `@SpringBootApplication` do in `StudentManagementApplication.java`?**
   It combines `@Configuration`, `@EnableAutoConfiguration`, and `@ComponentScan`, bootstrapping the Spring IoC container and embedded Tomcat server on port 8081.
2. **What is the difference between `@Controller` and `@RestController`?**
   `@RestController` combines `@Controller` and `@ResponseBody`, so return values from `HelloController` are serialized directly to JSON/text instead of looking up a view template.
3. **Why did we keep `HelloController`, `Student`, and `Course` in their original package?**
   To preserve 100% compatibility with Lab Experiments 1–9 (`/hello`, `/student`, `/students`, `/courses`) while adding CampusFlow features under `/api/v1/**`.
4. **How does Spring Data JPA eliminate boilerplate SQL in `StudentRepository`?**
   By extending `JpaRepository<Student, Integer>`, Spring generates runtime proxies for CRUD, sorting (`Sort`), pagination (`Pageable`), and derived queries like `findByNameContaining`.
5. **Explain the `@OneToMany` and `@ManyToOne` relationship in Experiment 6.**
   One `Student` has many `Course` records (`@OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)`), and each `Course` points back to one `Student` (`@ManyToOne`).
6. **Why are `@JsonManagedReference` and `@JsonBackReference` used on `Student` and `Course`?**
   They break infinite bidirectional JSON recursion (`Student -> Course -> Student -> ...`) during Jackson serialization.
7. **How does Bean Validation work in Experiment 7?**
   `@NotBlank` and `@Email` on `Student` fields are triggered by `@Valid` in controller parameters, throwing `MethodArgumentNotValidException` on invalid payloads.
8. **What is the role of `@RestControllerAdvice` in `GlobalExceptionHandler`?**
   It intercepts exceptions across all controllers globally and returns clean HTTP error payloads (e.g., `400 Bad Request` field-error maps for legacy lab routes and `ApiResponse` envelopes for `/api/v1/**`).
9. **Why did `open-in-view=false` require hydrating `courses` in `HelloController`?**
   With OSIV disabled, the Hibernate session closes after the repository call; calling `.size()` inside `@Transactional(readOnly = true)` initializes lazy `courses` safely before Jackson serializes the response.
10. **How did `StudentManagementApplicationTests` test the API without starting a real browser?**
    Using `@SpringBootTest` with `@AutoConfigureMockMvc`, `MockMvc` simulates HTTP requests (`GET /hello`, `POST /students`) through the full Spring Security and MVC pipeline.

### Section B: Architecture & Database Design

11. **Why did you choose a modular monolith instead of microservices?**
    A modular monolith keeps deployment, transactions, and academic evaluation simple and maintainable while enforcing clean separation across Controller, Service, Repository, DTO, and Security layers.
12. **Why did you introduce `AcademicCourse` and `Enrollment` instead of replacing `Course`?**
    Replacing `Course` would break Experiment 6's `@OneToMany` relationship. Keeping `Course` intact and adding `AcademicCourse` + `Enrollment` supports full many-to-many semester enrollments with capacity limits.
13. **Why does CampusFlow use Flyway instead of `spring.jpa.hibernate.ddl-auto=update`?**
    Flyway provides versioned, repeatable, non-destructive SQL migrations (`V1`, `V2`), whereas `ddl-auto=validate` ensures Hibernate only verifies entities match the migrated schema without altering data unexpectedly.
14. **How did Flyway adopt the existing MySQL `studentdb` without deleting the 6 existing students?**
    `spring.flyway.baseline-on-migrate=true` with `baseline-version=1` marked existing tables at V1 and applied `V2__campusflow_core_schema.sql` using `ALTER TABLE students ADD COLUMN ... DEFAULT NULL`.
15. **Why are all new foreign keys referencing `students(id)` defined as `INT` instead of `BIGINT`?**
    In MySQL, foreign key column types must exactly match the referenced primary key; `students.id` from Experiment 3 is `INT NOT NULL AUTO_INCREMENT`.
16. **How do you prevent duplicate course enrollments at both application and database levels?**
    `EnrollmentService` checks for active existing enrollments in the same semester/year, and `enrollments` has a composite unique constraint `uk_enrollment_unique`.
17. **Why do we use `JpaSpecificationExecutor` in `StudentRepository`?**
    It enables dynamic, type-safe filtering (`StudentSpecifications`) across optional search keywords, department, semester, status, and academic year without writing combinatorial repository methods.
18. **Why does `StudentService` map entities to `StudentDto` instead of returning entities directly?**
    DTOs prevent lazy-loading errors, avoid exposing `User` credentials/sensitive fields to unauthorized callers, and decouple API contracts from database schema changes.
19. **Why is `BigDecimal` used for `FeeRecord` and `PaymentRecord` instead of `double`?**
    `double` suffers from binary floating-point rounding inaccuracies; `BigDecimal` paired with MySQL `DECIMAL(12,2)` ensures exact currency arithmetic.
20. **How are `createdAt` and `updatedAt` timestamps populated consistently across MySQL and H2?**
    Using JPA `@PrePersist` and `@PreUpdate` lifecycle callbacks on entities.

### Section C: Security & Access Control

21. **How does CampusFlow authenticate web portal users securely?**
    `POST /api/v1/auth/login` verifies BCrypt password hashes via `CustomUserDetailsService` and saves the `SecurityContext` in an `HttpOnly`, `SameSite=Lax` server session cookie (`CAMPUSFLOW_SESSION`).
22. **Why not store JWTs or passwords in `localStorage`?**
    `localStorage` is readable by any JavaScript (vulnerable to XSS). `HttpOnly` session cookies cannot be read by client scripts.
23. **How does CSRF protection work between React/Axios and Spring Security?**
    Spring sets a readable `XSRF-TOKEN` cookie (`CookieCsrfTokenRepository.withHttpOnlyFalse()`), and Axios automatically sends its value in the `X-XSRF-TOKEN` header on `POST`/`PUT`/`PATCH`/`DELETE` requests.
24. **Why are there two `SecurityFilterChain` beans in `SecurityConfig`?**
    `@Order(1)` secures `/api/v1/**` with session cookies + CSRF + JSON 401/403 (no Basic Auth popup), while `@Order(2)` preserves HTTP Basic Auth for legacy Lab Experiments 1–9.
25. **How do you prevent brute-force login attacks?**
    `LoginRateLimiter` tracks failed login attempts per `(IP, username)` in a 5-minute sliding window and throws `TooManyRequestsException` (`429`) after 10 failures.
26. **How do you prevent a Student from viewing another Student's profile by changing the URL ID?**
    `StudentService.getById` checks `SecurityUtils.isStudent()` and compares `SecurityUtils.getCurrentStudentId()` with the requested ID, throwing `403 Forbidden` on mismatch.
27. **How is faculty course isolation enforced?**
    `AttendanceService` and `ExaminationService` verify that the course's assigned `faculty.id` matches `SecurityUtils.getCurrentFacultyId()` before allowing attendance or grade mutations.
28. **How do you prevent locking out the system by removing all admins?**
    `UserService.updateUser` checks `countActiveUsersByRole(ROLE_ADMIN)` and throws `BadRequestException` if an operation would deactivate or demote the last active administrator.
29. **What is spreadsheet formula injection (CWE-1236) and how does `CsvUtils` prevent it?**
    Malicious strings starting with `=`, `+`, `-`, `@`, tab, or CR can execute formulas in Excel; `CsvUtils.escapeCell` prefixes them with a single quote `'`.
30. **Why are database passwords never committed to Git?**
    `application.properties` uses `${DB_PASSWORD:}` and imports `application-local.properties`, which is listed in `.gitignore`.

### Section D: Academic Modules & Business Logic

31. **How is attendance percentage calculated in `AttendanceService`?**
    `((PRESENT + LATE + EXCUSED) / Total Recorded Sessions) * 100.0`, rounded to 1 decimal place, compared against the configurable `attendance.min_threshold` setting (default 75%).
32. **How are duplicate attendance entries prevented?**
    `class_sessions` enforces `UNIQUE (academic_course_id, session_date)`, `attendance_records` enforces `UNIQUE (class_session_id, student_id)`, and `markAttendance` upserts existing records cleanly.
33. **How does `ExaminationService` validate and compute grades?**
    It validates `0 <= marksObtained <= maxMarks`, computes percentage with `BigDecimal` `HALF_UP` rounding, assigns letter grades (`A+` through `F`), and checks `marksObtained >= passingMarks`.
34. **What happens when results are published?**
    `examination.resultsPublished` becomes `true`, students can view their published grades, and `NotificationService` generates an in-app notification for each enrolled student.
35. **What three conflicts does `TimetableService` detect before saving a slot?**
    (1) Classroom double-booking, (2) Faculty teaching overlap, and (3) Student group (`department + semester`) overlapping classes on the same day and term, plus `startTime < endTime`.
36. **How are fee statuses derived in `FeeService`?**
    If `paidAmount >= totalAmount` -> `PAID`; else if `dueDate < today` -> `OVERDUE`; else if `paidAmount > 0` -> `PARTIALLY_PAID`; else `UNPAID`.
37. **Why does `DepartmentService.delete` block deletion when students/faculty/courses exist?**
    To protect referential integrity; administrators are directed to archive the department instead.
38. **What does `ActivityLogService` record and what does it intentionally omit?**
    It logs action, entity type/ID, actor username/role, timestamp, and a safe summary — intentionally omitting passwords, tokens, and sensitive request bodies.

### Section E: React Frontend & Testing

39. **Why use Vite proxy during development?**
    Proxying `/api` on `localhost:5173` to `localhost:8081` keeps frontend and API requests same-origin in the browser, simplifying cookie and CSRF handling.
40. **How does `TanStack Query` improve UX compared to raw `useEffect` fetching?**
    It provides automatic caching, deduplication, loading/error flags, and `invalidateQueries` to refresh dependent lists and charts immediately after mutations.
41. **How does the Global Command Palette (`Ctrl + K`) work?**
    A keyboard listener toggles `CommandPalette`, debounces user input by 200ms, queries `/api/v1/search`, and displays role-authorized results grouped by category.
42. **How are forms validated on the frontend?**
    `React Hook Form` paired with `Zod` schemas (`zodResolver`) validates inputs synchronously before submitting to Axios, while server errors are surfaced via `extractApiError` and `Sonner` toasts.
43. **How does theme switching work without flickering?**
    `ThemeContext` toggles the `.dark` class on `<html>`, updating CSS custom properties (`--bg-main`, `--bg-card`, etc.) defined in `index.css`.
44. **How does `@tanstack/react-table` enhance `StudentsPage`?**
    It powers column visibility toggling, row selection checkboxes for bulk archiving, sorting triggers, and server-side pagination controls.
45. **How are charts implemented in `DashboardPage` and `ReportsPage`?**
    Using `Recharts` (`ResponsiveContainer`, `AreaChart`, `BarChart`) fed exclusively by real database aggregations from `/api/v1/dashboard` and `/api/v1/reports`.
46. **How do you test the backend safely without corrupting real MySQL data?**
    Tests activate `@ActiveProfiles("test")`, running Flyway migrations against an isolated in-memory H2 database in MySQL compatibility mode.
47. **How are frontend components tested?**
    `Vitest` + `@testing-library/react` + `jsdom` test form validation, password visibility toggle, `ProtectedRoute` role blocking, and `DataTable` states.
48. **How is route-level code splitting implemented?**
    Feature pages are loaded via `React.lazy` and `Suspense` inside `App.tsx`, keeping the initial login bundle small.
49. **How does the application handle reduced-motion accessibility?**
    `index.css` includes a `@media (prefers-reduced-motion: reduce)` rule that collapses animation/transition durations for users sensitive to motion.
50. **How does `DemoDataSeeder` avoid overwriting production or existing lab data?**
    It is guarded by `@ConditionalOnProperty(name = "campusflow.seed.enabled", havingValue = "true")`, skips seeding if departments/users already exist, and never deletes existing `students` rows.
51. **What happens if a user tries to access `/api/v1/users` as a Faculty or Student?**
    Frontend `ProtectedRoute` renders "Access Restricted", and backend `@PreAuthorize("hasRole('ADMIN')")` independently enforces `403 Forbidden`.
52. **Why should frontend role checks never be trusted alone?**
    Anyone can call API endpoints directly via `curl` or DevTools; true security must always be enforced on the Spring Boot server.
53. **How do printable reports and receipts avoid printing sidebars and buttons?**
    `index.css` uses `@media print` rules to hide `<aside>`, `<header>`, and `.no-print` elements.
54. **What are the HTTP status codes used by CampusFlow `/api/v1` APIs?**
    `200 OK`, `201 Created`, `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `409 Conflict`, `429 Too Many Requests`, and `500 Internal Server Error`.
55. **What would be required to deploy CampusFlow to production in the future?**
    Enabling HTTPS/TLS (`cookie.secure=true`), externalizing secrets to a vault/cloud environment, configuring production database backups, and adding centralized observability/metrics.
