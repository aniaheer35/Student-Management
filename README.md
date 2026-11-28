<div align="center">

# CampusFlow — Smart Student Management System

**Simplifying Academic Management**

A modern, full-stack **Enterprise Java (Spring Boot 4.1.1)** & **React + TypeScript** academic management platform built on top of **Enterprise Java Laboratory Experiments 1–9**.

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](#technology-stack)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen.svg)](#technology-stack)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](#technology-stack)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.7-3178C6.svg)](#technology-stack)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1.svg)](#database-architecture)
[![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200.svg)](#database-architecture)

</div>

---

## Table of Contents

1. [About CampusFlow](#about-campusflow)
2. [Role-Based Access & Personas](#role-based-access--personas)
3. [Complete Web Application Features](#complete-web-application-features)
4. [Application Screenshots](#application-screenshots)
5. [End-to-End System & Data Flow](#end-to-end-system--data-flow)
6. [Backend Architecture (Spring Boot + MySQL)](#backend-architecture-spring-boot--mysql)
7. [Frontend Architecture (React + TypeScript + Tailwind)](#frontend-architecture-react--typescript--tailwind)
8. [Database Architecture & ER Diagram](#database-architecture--er-diagram)
9. [REST API Reference](#rest-api-reference)
10. [Project Directory Structure](#project-directory-structure)
11. [Installation, Setup & Running Locally](#installation-setup--running-locally)
12. [Demo Accounts & Sample Dataset](#demo-accounts--sample-dataset)
13. [Automated Testing & Verification](#automated-testing--verification)
14. [Security Architecture](#security-architecture)
15. [Preserved Enterprise Java Lab Experiments 1–9](#preserved-enterprise-java-lab-experiments-19)
16. [Known Limitations & Future Roadmap](#known-limitations--future-roadmap)
17. [Additional Documentation](#additional-documentation)
18. [Author](#author)

---

## About CampusFlow

**CampusFlow** transforms a standard Enterprise Java CRUD laboratory project into a production-structured, multi-role **Student & Academic Management SaaS Platform**.

It is designed around two core goals:
1. **100% Academic Lab Compatibility:** Every endpoint, entity relationship (`Student` ↔ `Course`), Bean Validation rule, MockMvc test, and HTTP Basic Auth guard from **Experiments 1–9** remains intact and verifiable.
2. **Modern Enterprise Full-Stack Architecture:** Adds a clean layered backend (`/api/v1/**`), Flyway SQL migrations, HttpOnly cookie + CSRF session security, BCrypt RBAC, OpenAPI/Swagger documentation, and a responsive React + TypeScript dashboard inspired by modern SaaS tools.

---

## Role-Based Access & Personas

| Role | Spring Authority | Capabilities & Workspace Scope |
| :--- | :--- | :--- |
| **Administrator** | `ROLE_ADMIN` | Full access across Students, Faculty, Departments, Courses, Enrollments, Attendance, Examinations, Grades, Timetable, Fees & Receipts, Announcements, Reports & Analytics, User Management, Activity Logs, and Institutional Settings. |
| **Faculty** | `ROLE_FACULTY` | Views assigned courses & enrolled student rosters, marks/edits daily attendance for assigned courses, creates exams and enters/publishes student marks for assigned courses, views teaching timetable & reports, and publishes announcements. |
| **Student** | `ROLE_STUDENT` | Views personal overview dashboard, own profile, enrolled courses (with self-enrollment/cancellation), personal attendance summary & session history, published exam grades & printable report cards, personal weekly timetable, fee status & receipts, and announcements. |

> **Server-Side Ownership Enforcement:** Authorization is never enforced only by hiding UI buttons. Backend services verify ownership on every sensitive call (e.g., `StudentService`, `AttendanceService`, `ExaminationService`, `FeeService`) and reject unauthorized cross-user access with `403 Forbidden`.

---

## Complete Web Application Features

### 1. Role-Aware Overview Dashboard (`/overview`)
- Personalized greeting, active academic year badge (`AY 2026-27`), and role-specific quick actions.
- **Database-Backed KPI Cards:** Total Students, Active Students, Total Faculty, Active Courses, Average Attendance %, and Pending Fees (no hardcoded numbers).
- **Interactive Recharts Visualizations:** Attendance Overview (`AreaChart`), Students by Department / Course Enrollment (`BarChart`), Monthly Enrollments (`BarChart`), Academic Performance Grade Distribution (`BarChart`), and Fee Collection vs Pending (`BarChart`).
- **Operational Widgets:** Upcoming Examinations, Recent Announcements, Low-Attendance Warning Alerts (`< 75%`), Upcoming Classes, and Recent Administrative Activity Logs.

### 2. Student Management & Tabbed Profiles (`/students`, `/students/:id`)
- Debounced search across **name, email, and roll number**.
- Multi-criteria server-side filtering by **Department**, **Semester**, and **Enrollment Status** (`ACTIVE`, `INACTIVE`, `GRADUATED`, `ARCHIVED`).
- Server-side pagination & sorting (`TanStack Table`), dynamic **column visibility toggles**, row selection, and **bulk archive**.
- Side drawer for creating/editing students with **React Hook Form + Zod** validation.
- Safe archival/restore and dependency-checked deletion (blocks permanent delete if enrollments or fee records exist).
- **CWE-1236 Safe CSV Export** of filtered student directories.
- **6-Tab Student Profile:** `Overview`, `Personal Information`, `Courses`, `Attendance`, `Grades`, and `Fees`.

### 3. Department & Faculty Management (`/departments`, `/faculty`, `/faculty/:id`)
- **Departments:** Switchable Grid Cards / Table views displaying real-time student, faculty, and course counts per department, archive support, and safe delete guards.
- **Faculty:** Searchable directory with department filter, archive/restore workflow, and **Faculty Profile Pages** displaying assigned courses and weekly teaching schedules.

### 4. Course Catalog & Enrollments (`/courses`, `/enrollments`)
- **Courses:** Grid and table views with live **enrollment capacity progress bars**, faculty assignment, archive/restore, and slide-over **Enrolled Student Roster** drawer.
- **Enrollments:** Transactional course registration enforcing:
  - Duplicate enrollment prevention (DB unique constraint + `409 Conflict`)
  - Seat capacity checks (`enrolledCount < maxCapacity`)
  - Active student & active course validation
  - Enrollment cancellation & history

### 5. Attendance Management (`/attendance`)
- **Faculty / Admin Workflow:** Select assigned course, session date, and topic → load enrolled roster → **Bulk Mark All Present** or toggle `PRESENT`, `LATE`, `EXCUSED`, `ABSENT` per student → save idempotently without duplicate session-student rows.
- **Formula (Transparent & Configurable):**
  $$\text{Attendance \%} = \frac{\text{Present} + \text{Late} + \text{Excused}}{\text{Total Recorded Sessions}} \times 100$$
- Automatic low-attendance flagging against the configurable threshold (default `75%`), Recharts course standing bar chart, and CSV export.

### 6. Examinations & Grades (`/examinations`, `/grades`)
- Schedule examinations (`QUIZ`, `ASSIGNMENT`, `MID_SEMESTER`, `END_SEMESTER`, `PRACTICAL`) with configurable max marks and passing marks.
- Bulk marks entry drawer enforcing `0 <= marksObtained <= maxMarks`.
- Automatic percentage calculation (`BigDecimal` `HALF_UP`), configurable letter grading (`A+` through `F`), and pass/fail evaluation.
- **One-click Result Publishing** that unlocks student visibility and triggers in-app notifications for enrolled students.
- Grade distribution chart and **Print-ready Academic Report** (`@media print` hides navigation chrome).

### 7. Academic Timetable (`/timetable`)
- Day-by-day color-coded weekly schedule filterable by department, semester, or faculty (automatically scoped to enrolled courses for students).
- **3-Way Scheduling Conflict Detection** on create/update:
  1. Classroom double-booking overlap
  2. Faculty teaching time overlap
  3. Student group (`department + semester`) time overlap
  4. `startTime < endTime` validation

### 8. Fee Management & Payment Receipts (`/fees`)
- Assign fees across `TUITION`, `HOSTEL`, `EXAMINATION`, `LIBRARY`, and `OTHER` categories using exact `BigDecimal` arithmetic.
- Record manual payments with unique payment reference validation and overpayment prevention.
- **Automatic Status Derivation:** `PAID`, `PARTIALLY_PAID`, `OVERDUE` (past due date with remaining balance), or `UNPAID`.
- Slide-over **Payment History & Printable Receipt** drawer plus CSV export.

### 9. Announcements, Notifications, Reports, Users, Audit Logs & Settings
- **Announcements (`/announcements`):** Category (`ACADEMIC`, `EXAMINATION`, `ADMINISTRATIVE`, `EVENTS`, `GENERAL`), priority (`LOW`–`URGENT`), audience targeting (`ALL`, `STUDENTS`, `FACULTY`), draft/publish/archive lifecycle, and automatic user notifications on publish.
- **In-App Notifications:** Topbar notification bell with unread count badge, click-to-navigate, mark-as-read, and mark-all-read.
- **Reports & Analytics (`/reports`):** Filterable by department and semester with Recharts comparisons (course attendance, exam performance, fee collection, faculty workload table), CSV export, and printable layout.
- **User Management (`/users`):** Admin user creation, role assignment, student/faculty record linking, activation toggle (with **last active administrator protection**), and password reset.
- **Activity Logs (`/activity-logs`):** Searchable, filterable audit trail logging actions, entities, actors, and timestamps without storing passwords or tokens.
- **Settings (`/settings`):** Profile overview, secure password change (`BCrypt` verified), Light/Dark appearance switch, and Admin configuration for institution name, academic year, attendance threshold, and pass percentage.
- **Productivity & UX:** `Ctrl + K` / `Cmd + K` **Global Command Palette** (grouped debounced search + quick navigation), Light & Dark themes (`#F8FAFC`/`#FFFFFF`/`#4F46E5` and `#0B1120`/`#0F172A`/`#111C30`), mobile navigation drawer, skeleton loaders, empty/error states, and Sonner toast notifications.

---

## Application Screenshots

| Split-Screen Login | Admin Dashboard (Light Theme) |
| :---: | :---: |
| ![Login](docs/screenshots/01-login.png) | ![Dashboard Light](docs/screenshots/02-dashboard-light.png) |

| Admin Dashboard (Dark Theme) | Student Directory (TanStack Table) |
| :---: | :---: |
| ![Dashboard Dark](docs/screenshots/03-dashboard-dark.png) | ![Students Directory](docs/screenshots/04-students.png) |

| Attendance Tracking & Charts | Academic Timetable |
| :---: | :---: |
| ![Attendance](docs/screenshots/05-attendance.png) | ![Timetable](docs/screenshots/06-timetable.png) |

| Fee Management & Receipts | Reports & Analytics |
| :---: | :---: |
| ![Fees](docs/screenshots/07-fees.png) | ![Reports](docs/screenshots/08-reports.png) |

| Mobile Responsive (`390px`) |
| :---: |
| ![Mobile Dashboard](docs/screenshots/09-mobile-dashboard.png) |

---

## End-to-End System & Data Flow

### Overall Full-Stack Architecture & Request Pipeline

```mermaid
flowchart LR
    UI["React 18 + TypeScript SPA<br/>(localhost:5173)"]
    RQ["TanStack React Query<br/>(Cache & Mutations)"]
    AX["Axios Client<br/>(withCredentials + X-XSRF-TOKEN)"]
    PX["Vite Dev Proxy<br/>(/api/* -> :8081)"]
    SEC["Spring Security Chains<br/>Chain 1: /api/v1/** (Cookie + CSRF)<br/>Chain 2: Lab Basic Auth"]
    CTL["REST Controllers<br/>(@Valid + @PreAuthorize)"]
    SVC["Service Layer<br/>(@Transactional + Ownership + Audit)"]
    REPO["JPA Repositories &<br/>Specifications"]
    DB[("MySQL 8 (studentdb)<br/>Flyway V1 & V2")]

    UI --> RQ --> AX --> PX --> SEC --> CTL --> SVC --> REPO --> DB
```

### Authentication & Protected Mutation Data Flow (Sequence Diagram)

```mermaid
sequenceDiagram
    actor User
    participant React as React LoginPage / Axios
    participant Security as Spring Security Chain 1
    participant AuthCtrl as AuthController & RateLimiter
    participant DB as MySQL (users, roles, activity_logs)

    User->>React: Enter username & password
    React->>Security: GET /api/v1/auth/csrf
    Security-->>React: 200 OK + Set-Cookie: XSRF-TOKEN
    React->>Security: POST /api/v1/auth/login (JSON credentials)
    Security->>AuthCtrl: Route to AuthController.login()
    AuthCtrl->>AuthCtrl: Check LoginRateLimiter (max 10 fails / 5 min)
    AuthCtrl->>DB: Load UserDetails & verify BCrypt hash
    DB-->>AuthCtrl: User + Roles + linked studentId/facultyId
    AuthCtrl->>Security: Save SecurityContext in HttpSession
    AuthCtrl->>DB: Insert LOGIN_SUCCESS into activity_logs
    AuthCtrl-->>React: 200 OK + HttpOnly CAMPUSFLOW_SESSION + UserProfileDto
    React->>Security: GET /api/v1/auth/csrf (refresh CSRF for new session)
    React->>User: Redirect to /overview & render role dashboard

    Note over React,DB: Subsequent Mutation (e.g. POST /api/v1/students)
    React->>Security: POST /api/v1/students (Cookie + X-XSRF-TOKEN)
    Security->>Security: Validate Session + CSRF + ROLE_ADMIN
    Security->>DB: StudentService validates, saves & logs audit entry
    DB-->>React: 201 Created -> React Query invalidates ["students", "dashboard"]
```

### Key Module Data Flows

1. **Student Creation & Directory Filtering:**
   `StudentsPage` (Zod validation + `useMutation`) → `POST /api/v1/students` → `StudentV1Controller` (`@PreAuthorize("hasRole('ADMIN')")`) → `StudentService` (checks unique email/roll, resolves `Department`, saves `Student`, writes `ActivityLog`) → returns `StudentDto` → TanStack Query invalidates `["students"]` & `["dashboard"]` → `GET /api/v1/students` uses `StudentSpecifications` + `Pageable` to query MySQL with dynamic SQL `WHERE` + `LIMIT/OFFSET`.
2. **Course Enrollment:**
   `EnrollmentsPage` → `POST /api/v1/enrollments` → `EnrollmentService.enroll()` (`@Transactional`) verifies student ownership (if student role), active status, absence of duplicate `(student, course, semester, year)`, and `enrolledCount < maxCapacity` → persists `Enrollment` → refreshes seat progress bars.
3. **Attendance Recording:**
   `AttendancePage` → `POST /api/v1/attendance/mark` → `AttendanceService` verifies faculty owns the course (or user is Admin), finds/creates `(course, sessionDate)` `ClassSession`, upserts each student's `AttendanceRecord` (preventing duplicates), and recalculates percentages against the configured threshold (`75%`).
4. **Examinations, Grading & Notifications:**
   `ExaminationsPage` → `POST /api/v1/grades/bulk` (`0 <= marks <= maxMarks`, computes percentage, letter grade, pass/fail) → `PATCH /api/v1/examinations/{id}/publish` sets `resultsPublished=true` and triggers `NotificationService` to insert unread notifications for enrolled students.
5. **Fee Billing & Payments:**
   `FeesPage` → `POST /api/v1/fees/{id}/payments` → `FeeService` checks unique `paymentReference` and `amount <= outstandingBalance` using `BigDecimal`, inserts `PaymentRecord`, adds to `paidAmount`, and derives updated `FeeStatus` (`PAID`, `PARTIALLY_PAID`, `OVERDUE`, `UNPAID`).

---

## Backend Architecture (Spring Boot + MySQL)

- **Runtime:** Java 21, Spring Boot 4.1.1, Embedded Tomcat on port **8081**.
- **Layer Responsibilities:**
  - `config/` — `SecurityConfig` (dual ordered filter chains, CORS, SPA CSRF handler), `OpenApiConfig` (Swagger UI metadata), `DemoDataSeeder` (`dev`-only idempotent seeding).
  - `controller/` — Preserved `HelloController` + 17 versioned `/api/v1/*` REST controllers.
  - `service/` — Transactional business rules, role ownership checks, CSV generation, and audit logging.
  - `repository/` & `specification/` — 19 Spring Data JPA repositories + `StudentSpecifications` for type-safe dynamic filtering.
  - `entity/` & `enums/` — 17 normalized CampusFlow entities + preserved `Student` & `Course` entities.
  - `dto/request/` & `dto/response/` — Immutable Java 21 `record` DTOs + standardized `ApiResponse<T>` and `PageResponse<T>` wrappers.
  - `exception/` — `GlobalExceptionHandler` (`@RestControllerAdvice`) returning flat error maps for legacy lab routes (preserving Experiment 7) and structured `ApiResponse` errors (`400`, `401`, `403`, `404`, `409`, `429`, `500`) for `/api/v1/**`.
  - `security/` — `CampusFlowUserDetails`, `CustomUserDetailsService`, `LoginRateLimiter`, `SecurityUtils`.

### Standardized `/api/v1/**` Response Envelopes

Success:
```json
{
  "success": true,
  "message": "Student created successfully",
  "data": { "id": 67, "name": "Aarav Sharma", "rollNumber": "CF26CSE067" },
  "timestamp": "2026-11-28T10:30:00"
}
```

Validation Error (`400 Bad Request`):
```json
{
  "success": false,
  "message": "Validation failed",
  "errors": {
    "email": "Please provide a valid email address"
  },
  "timestamp": "2026-11-28T10:30:00"
}
```

---

## Frontend Architecture (React + TypeScript + Tailwind)

- **Runtime:** React 18, TypeScript 5.7, Vite 5 (`http://localhost:5173`, proxying `/api` → `http://localhost:8081`).
- **Design System & Color Tokens (`frontend/src/index.css` & `tailwind.config.js`):**
  - **Light Theme:** Main `#F8FAFC`, Card/Sidebar `#FFFFFF`, Brand `#4F46E5` / `#6366F1`, Primary Text `#0F172A`, Secondary Text `#64748B`, Border `#E2E8F0`.
  - **Dark Theme:** Main `#0B1120`, Sidebar `#0F172A`, Card `#111C30`, Border `#263449`, Text `#F8FAFC` / `#94A3B8`, Accent `#818CF8`.
  - **Accessibility:** Keyboard-navigable controls, `Ctrl+K` shortcut, visible focus rings, `@media (prefers-reduced-motion: reduce)`, and `@media print` clean report stylesheets.
- **State, Forms & Routing:**
  - **TanStack React Query:** Caches server state and invalidates dependent queries after mutations.
  - **Axios Client (`src/services/api.ts`):** Sends `withCredentials: true`, attaches `X-XSRF-TOKEN` on mutating requests, and triggers global session-expiry handling on `401`.
  - **React Hook Form + Zod:** Strict client-side schema validation matching backend DTO constraints.
  - **Code Splitting:** All feature pages are lazy-loaded via `React.lazy` + `Suspense` and guarded by `ProtectedRoute` + `ErrorBoundary`.

---

## Database Architecture & ER Diagram

Migrations live in `src/main/resources/db/migration/`:
- `V1__init_lab_schema.sql`: `students` and `course` baseline tables.
- `V2__campusflow_core_schema.sql`: Expands `students` non-destructively and adds normalized CampusFlow tables with foreign keys, unique constraints, and indexes.

```mermaid
erDiagram
    DEPARTMENTS ||--o{ STUDENTS : contains
    DEPARTMENTS ||--o{ FACULTY : employs
    DEPARTMENTS ||--o{ ACADEMIC_COURSES : offers
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o| STUDENTS : links
    USERS ||--o| FACULTY : links
    FACULTY ||--o{ ACADEMIC_COURSES : teaches
    STUDENTS ||--o{ COURSE : "lab Ex.6 legacy"
    STUDENTS ||--o{ ENROLLMENTS : registers
    ACADEMIC_COURSES ||--o{ ENROLLMENTS : receives
    ACADEMIC_COURSES ||--o{ CLASS_SESSIONS : schedules
    CLASS_SESSIONS ||--o{ ATTENDANCE_RECORDS : tracks
    STUDENTS ||--o{ ATTENDANCE_RECORDS : attends
    ACADEMIC_COURSES ||--o{ EXAMINATIONS : conducts
    EXAMINATIONS ||--o{ GRADES : records
    STUDENTS ||--o{ GRADES : earns
    ACADEMIC_COURSES ||--o{ TIMETABLE_ENTRIES : slotted
    STUDENTS ||--o{ FEE_RECORDS : billed
    FEE_RECORDS ||--o{ PAYMENT_RECORDS : paid_by
    USERS ||--o{ NOTIFICATIONS : receives
```

---

## REST API Reference

- **Interactive Swagger UI:** `http://localhost:8081/swagger-ui.html`
- **OpenAPI 3 JSON:** `http://localhost:8081/v3/api-docs`

| Domain | Endpoints |
| :--- | :--- |
| **Lab Experiments 1–9** | `GET /hello`, `GET /student`, `GET/POST /students`, `GET/PUT/DELETE /students/{id}`, `GET /students/sort/name`, `GET /students/page`, `GET /students/search/...`, `GET /courses`, `POST /students/{studentId}/courses` |
| **Auth** | `GET /api/v1/auth/csrf`, `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me`, `POST /api/v1/auth/change-password` |
| **Dashboard & Search** | `GET /api/v1/dashboard`, `GET /api/v1/search?q=...` |
| **Students** | `GET/POST /api/v1/students`, `GET/PUT/DELETE /api/v1/students/{id}`, `PATCH /api/v1/students/{id}/archive\|restore`, `GET /api/v1/students/export` |
| **Departments & Faculty** | `GET/POST /api/v1/departments`, `PUT/DELETE /api/v1/departments/{id}`, `PATCH /api/v1/departments/{id}/archive`, `GET/POST /api/v1/faculty`, `GET/PUT /api/v1/faculty/{id}`, `PATCH /api/v1/faculty/{id}/archive\|restore` |
| **Courses & Enrollments** | `GET/POST /api/v1/courses`, `GET/PUT /api/v1/courses/{id}`, `GET /api/v1/courses/{id}/students`, `GET/POST /api/v1/enrollments`, `GET /api/v1/enrollments/student/{studentId}`, `PATCH /api/v1/enrollments/{id}/cancel` |
| **Attendance** | `POST /api/v1/attendance/mark`, `GET /api/v1/attendance/courses/{courseId}/sessions\|session\|summary\|export`, `GET /api/v1/attendance/students/{studentId}\|/summary` |
| **Exams & Grades** | `GET/POST /api/v1/examinations`, `PATCH /api/v1/examinations/{id}/publish`, `GET /api/v1/examinations/{id}/grades`, `POST /api/v1/grades/bulk`, `GET /api/v1/grades/student/{studentId}` |
| **Timetable & Fees** | `GET/POST /api/v1/timetable`, `PUT/DELETE /api/v1/timetable/{id}`, `GET/POST /api/v1/fees`, `GET/POST /api/v1/fees/{feeId}/payments`, `GET /api/v1/fees/export` |
| **Admin & System** | `/api/v1/announcements/**`, `/api/v1/notifications/**`, `/api/v1/reports/**`, `/api/v1/users/**`, `/api/v1/activity-logs`, `/api/v1/settings` |

Full details in [docs/API-DOCUMENTATION.md](docs/API-DOCUMENTATION.md).

---

## Project Directory Structure

```text
student-management/
├── pom.xml
├── .env.example
├── .gitignore
├── mvnw / mvnw.cmd
├── README.md
├── docs/                                # Architecture, DB, API, Lab, Hinglish Guide, 55 Viva Q&A, Screenshots
├── frontend/                            # React + TypeScript + Vite SPA
│   ├── index.html
│   ├── package.json
│   ├── tailwind.config.js
│   ├── tsconfig.json
│   ├── vite.config.ts
│   ├── public/favicon.svg
│   └── src/
│       ├── components/                  # ui/, layout/, shared/ (DataTable, CommandPalette, ProtectedRoute)
│       ├── contexts/                    # AuthContext, ThemeContext
│       ├── features/                    # 16 domain feature modules
│       ├── lib/                         # Utilities & formatters
│       ├── services/                    # Axios API & CSRF client
│       ├── test/                        # Vitest suite
│       ├── types/                       # TypeScript interfaces
│       ├── App.tsx
│       └── main.tsx
└── src/
    ├── main/java/com/example/ucs067/studentmanagement/
    │   ├── StudentManagementApplication.java
    │   ├── Student.java / Course.java   # Preserved Lab Entities
    │   ├── config/                      # SecurityConfig, OpenApiConfig, DemoDataSeeder
    │   ├── controller/                  # HelloController + 17 /api/v1/* Controllers
    │   ├── dto/                         # request/ & response/ Java records
    │   ├── entity/                      # 17 CampusFlow JPA entities
    │   ├── enums/                       # Typed domain enums
    │   ├── exception/                   # GlobalExceptionHandler & custom exceptions
    │   ├── repository/                  # 19 Spring Data JPA repositories
    │   ├── security/                    # CustomUserDetailsService, SecurityUtils, LoginRateLimiter
    │   ├── service/                     # Transactional business logic
    │   ├── specification/               # Dynamic JPA Specifications
    │   └── util/                        # CsvUtils (formula-injection safe)
    ├── main/resources/
    │   ├── application.properties
    │   ├── application-dev.properties
    │   └── db/migration/                # V1 & V2 Flyway SQL migrations
    └── test/
        ├── java/.../StudentManagementApplicationTests.java
        ├── java/.../CampusFlowIntegrationTests.java
        └── resources/application-test.properties
```

---

## Installation, Setup & Running Locally

### Prerequisites
- **Java JDK 21+**
- **MySQL Server 8.0+** running on `localhost:3306`
- **Node.js 20+** and **npm 10+**

### Step 1: Create the MySQL Database
```sql
CREATE DATABASE IF NOT EXISTS studentdb;
```

### Step 2: Configure MySQL Credentials (Safe & Git-Ignored)
Create `application-local.properties` in the project root (git-ignored):
```properties
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
```
*(Alternatively, set `$env:DB_USERNAME` and `$env:DB_PASSWORD` in PowerShell — see `.env.example`.)*

### Step 3: Start the Backend (Terminal 1 — Port `8081`)
With fictional development sample data enabled:
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```
Without demo seeding:
```powershell
.\mvnw.cmd spring-boot:run
```

### Step 4: Start the Frontend (Terminal 2 — Port `5173`)
```powershell
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser.

---

## Demo Accounts & Sample Dataset

Activating the `dev` profile (`--spring.profiles.active=dev` or `CAMPUSFLOW_SEED_ENABLED=true`) runs `DemoDataSeeder` idempotently, populating 5 departments, 12 faculty, 60 fictional students, 15 academic courses, enrollments, multi-week attendance, exams/grades, timetable entries, fees, and announcements **without modifying existing student rows**.

| Role | Username | Default Dev Password | Override Env Variable |
| :--- | :--- | :--- | :--- |
| **Administrator** | `admin` | `Admin@123` | `DEMO_ADMIN_PASSWORD` |
| **Faculty** | `faculty` | `Faculty@123` | `DEMO_FACULTY_PASSWORD` |
| **Student** | `student` | `Student@123` | `DEMO_STUDENT_PASSWORD` |

---

## Automated Testing & Verification

### Backend Suite (JUnit 5 + MockMvc + H2 + Flyway)
Uses `src/test/resources/application-test.properties` (`@ActiveProfiles("test")`) so your MySQL `studentdb` is never touched:
```powershell
.\mvnw.cmd test
```
Verified **9/9 passing tests** across `StudentManagementApplicationTests` (Lab Experiments 1–9 compatibility) and `CampusFlowIntegrationTests` (Auth, RBAC, Ownership, Enrollments, Attendance, Grading, Timetable Conflicts, `BigDecimal` Fees, CSV Sanitization).

### Frontend Suite & Production Build
```powershell
cd frontend
npm test
npm run build
```
Verified **3/3 Vitest tests passing** and clean `tsc -b && vite build` production bundle.

---

## Security Architecture

- **Password Storage:** BCrypt (`BCryptPasswordEncoder`).
- **Session & Cookie Security:** `HttpOnly`, `SameSite=Lax` cookie (`CAMPUSFLOW_SESSION`) with session fixation migration; no tokens or passwords stored in `localStorage`.
- **CSRF & CORS:** `CookieCsrfTokenRepository` (`XSRF-TOKEN` / `X-XSRF-TOKEN`) + `SpaCsrfTokenRequestHandler`; CORS locked to configured frontend origins.
- **Brute-Force Mitigation:** `LoginRateLimiter` blocks after 10 failed login attempts in 5 minutes (`429 Too Many Requests`).
- **Authorization & Safe Exports:** `@PreAuthorize` + service-layer ownership checks + `CsvUtils` formula-injection escaping (`CWE-1236`).

---

## Preserved Enterprise Java Lab Experiments 1–9

| Exp | Topic | Implementation |
| :---: | :--- | :--- |
| **1** | Spring Boot Setup & REST | `StudentManagementApplication`, `GET /hello` |
| **2** | JSON Responses | `GET /student` returning `Student` JSON |
| **3** | In-Memory CRUD | Migrated to JPA in Exp. 4 (reference documented in `docs/LAB-EXPERIMENTS.md`) |
| **4** | MySQL & Spring Data JPA | `StudentRepository`, `/students` CRUD |
| **5** | Derived Queries, Pagination & Sorting | `/students/sort/name`, `/students/page`, `/students/search/...` |
| **6** | Student–Course Relationships | `@OneToMany` / `@ManyToOne` on `Student` & `Course`, `/courses` |
| **7** | Validation & Exception Handling | `@NotBlank`, `@Email`, `@Valid`, `GlobalExceptionHandler` |
| **8** | Automated API Testing | `StudentManagementApplicationTests` with `MockMvc` |
| **9** | Spring Security | `SecurityConfig` preserving HTTP Basic compatibility on legacy routes |

---

## Known Limitations & Future Roadmap

- **In-Memory Rate Limiter:** `LoginRateLimiter` runs per JVM node; distributed production hosting would use a shared store.
- **Manual Fee Recording:** Payments are recorded manually by admins with receipt references (no online payment gateway).
- **In-App Notifications Only:** External SMTP email or SMS gateways are not configured.
- **Production Hosting Note:** Public production deployment requires HTTPS/TLS (`server.servlet.session.cookie.secure=true`), secret manager integration, and externalized backups.

---

## Additional Documentation

- [docs/LEARNING-GUIDE.md](docs/LEARNING-GUIDE.md) — Beginner-friendly Hinglish guide + 7 complete execution flows
- [docs/VIVA-QUESTIONS.md](docs/VIVA-QUESTIONS.md) — 55 project-specific viva & interview questions
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Detailed backend & security architecture
- [docs/DATABASE-DESIGN.md](docs/DATABASE-DESIGN.md) — Flyway schema & Mermaid ER diagram
- [docs/API-DOCUMENTATION.md](docs/API-DOCUMENTATION.md) — Complete REST endpoint catalog
- [docs/LAB-EXPERIMENTS.md](docs/LAB-EXPERIMENTS.md), [docs/LAB-VERIFICATION.md](docs/LAB-VERIFICATION.md) & [docs/LAB-EXPERIMENTS-ORIGINAL-README.md](docs/LAB-EXPERIMENTS-ORIGINAL-README.md) — Lab 1–9 verification & original lab report
- [docs/SETUP-GUIDE.md](docs/SETUP-GUIDE.md), [docs/TESTING-GUIDE.md](docs/TESTING-GUIDE.md), [docs/SECURITY.md](docs/SECURITY.md)

---

## Author

- **Name:** Anil Kumar Aheer (`ucs067` / `aniaheer35`)
- **Roll Number:** `12411067`
- **Institute:** Indian Institute of Information Technology, Sonipat
- **Course:** Enterprise Java Lab-Experiment (Experiments 1–9 + CampusFlow Full-Stack Upgrade)
- **GitHub:** [https://github.com/aniaheer35/Student-Management](https://github.com/aniaheer35/Student-Management)
