# Advanced Features Added Beyond Lab Experiments 1–9

While keeping the original Lab Experiments 1–9 (`HelloController`, `Student`, `Course`, `StudentRepository`, `CourseRepository`, HTTP Basic compatibility) intact, **CampusFlow** adds enterprise full-stack capabilities:

1. **Layered Backend & Flyway Migrations:** Dedicated Service, DTO, Specification, and Migration layers (`V1` baseline + `V2` normalized schema).
2. **Cookie-Based Session Auth + CSRF + RBAC:** BCrypt-hashed DB users across `ROLE_ADMIN`, `ROLE_FACULTY`, and `ROLE_STUDENT`, sliding-window brute-force `LoginRateLimiter`, and service-level resource ownership checks.
3. **Modern React + TypeScript SaaS Frontend:** Collapsible sidebar, mobile drawer, Light/Dark themes, `Ctrl+K` Global Command Palette, Notification Bell, TanStack Table with column toggles & sorting, and Recharts analytics.
4. **Department, Faculty, Course Catalog & Enrollment Modules:** Real capacity enforcement, duplicate prevention, safe archive/restore, and dependency-safe deletion.
5. **Attendance Management:** Course session rosters, bulk mark all present, configurable 75% warning threshold, and CSV export.
6. **Examinations & Grades:** Bulk marks entry, configurable letter grades, result publication notifications, and printable student reports.
7. **Academic Timetable:** Weekly calendar grid with classroom, faculty, and student-group conflict detection.
8. **Fee & Payment Tracking:** `BigDecimal` balance calculations, automatic status derivation (`UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`), manual payment receipts, and CSV exports.
9. **Announcements, Audit Trail, Reports & Settings:** Audience-targeted notices, automatic in-app notifications, searchable activity logs, and configurable institutional settings.
