# Changelog

## [2.0.0] — CampusFlow Full-Stack Enterprise Upgrade
- Added Flyway database migrations (`V1__init_lab_schema.sql`, `V2__campusflow_core_schema.sql`).
- Added dual Spring Security filter chains (HttpOnly session cookie + CSRF for `/api/v1/**`; preserved HTTP Basic Auth for legacy lab endpoints).
- Added 17 JPA entities, repositories, services, DTOs, and `/api/v1/**` REST controllers covering Departments, Faculty, Courses, Enrollments, Attendance, Examinations, Grades, Timetable, Fees, Announcements, Notifications, Reports, Users, Activity Logs, Settings, and Global Search.
- Added OpenAPI 3 / Swagger UI (`springdoc-openapi-starter-webmvc-ui`).
- Added optional, idempotent `DemoDataSeeder` under `dev` profile.
- Built modern React 18 + TypeScript + Tailwind CSS frontend in `frontend/` with Light/Dark themes, `Ctrl+K` Command Palette, Recharts visualizations, and Vitest unit tests.
- Added comprehensive documentation (`docs/`).

## [1.0.0] — Enterprise Java Lab Experiments 1–9 Baseline
- Initial Spring Boot REST API (`HelloController`, `Student`, `Course`, MySQL + JPA, pagination/sorting, Bean Validation, `GlobalExceptionHandler`, MockMvc tests, Spring Security Basic Auth).
