# CampusFlow — Database Design & Migrations

## 1. Migration Strategy (Flyway)

Schema evolution is controlled by **Flyway** (`src/main/resources/db/migration/`):
- **`V1__init_lab_schema.sql`**: Establishes the original Lab Experiments 1–9 schema (`students` and `course` tables).
- **`V2__campusflow_core_schema.sql`**: Non-destructively expands `students` with nullable profile columns (`roll_number`, `department_id`, `semester`, etc.) and adds normalized CampusFlow tables (`departments`, `users`, `roles`, `user_roles`, `faculty`, `academic_courses`, `enrollments`, `class_sessions`, `attendance_records`, `examinations`, `grades`, `timetable_entries`, `fee_records`, `payment_records`, `announcements`, `notifications`, `activity_logs`, `application_settings`).

`spring.flyway.baseline-on-migrate=true` and `spring.flyway.baseline-version=1` allow Flyway to adopt an existing `studentdb` safely without deleting or overwriting pre-existing student/course rows, while `spring.jpa.hibernate.ddl-auto=validate` prevents Hibernate from executing destructive DDL.

## 2. Entity Relationship Diagram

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

## 3. Key Integrity Constraints

- **Unique Constraints:** `departments.code`, `departments.name`, `users.username`, `users.email`, `students.roll_number`, `faculty.employee_code`, `academic_courses.course_code`, `payment_records.payment_reference`.
- **Composite Uniqueness:**
  - `enrollments (student_id, academic_course_id, semester, academic_year)` prevents duplicate course registrations.
  - `class_sessions (academic_course_id, session_date)` and `attendance_records (class_session_id, student_id)` prevent duplicate attendance records.
  - `grades (examination_id, student_id)` ensures one grade entry per student per examination.
- **Financial Precision:** All fee and payment amounts use `DECIMAL(12,2)` in MySQL mapped to `java.math.BigDecimal`.
