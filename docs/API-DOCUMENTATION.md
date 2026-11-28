# CampusFlow — API Documentation

Interactive OpenAPI 3 / Swagger UI is available when the backend is running:
- **Swagger UI:** `http://localhost:8081/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8081/v3/api-docs`

## 1. Preserved Lab Endpoints (HTTP Basic Auth, except `/hello`)

| Method | Path | Description |
| :--- | :--- | :--- |
| `GET` | `/hello` | Public greeting (Exp. 1) |
| `GET` | `/student` | Sample JSON student (Exp. 2) |
| `GET` / `POST` | `/students` | List / create student (Exp. 3–4, 7) |
| `GET` / `PUT` / `DELETE` | `/students/{id}` | Read / update / delete student (Exp. 4) |
| `GET` | `/students/sort/name` | Sort students by name (Exp. 5) |
| `GET` | `/students/page` | Paginated students (Exp. 5) |
| `GET` | `/students/search/name/{name}` | Exact name search (Exp. 5) |
| `GET` | `/students/search/name/contains/{keyword}` | Substring name search (Exp. 5) |
| `GET` | `/students/search/email/{email}` | Email search (Exp. 5) |
| `GET` | `/courses` | List lab courses (Exp. 6) |
| `POST` | `/students/{studentId}/courses` | Add course to student (Exp. 6) |

## 2. CampusFlow Enterprise API (`/api/v1/**`)

All `/api/v1/**` endpoints use HttpOnly cookie sessions (`CAMPUSFLOW_SESSION`) + CSRF (`X-XSRF-TOKEN`) and return the standardized envelope:
```json
{
  "success": true,
  "message": "...",
  "data": {}
}
```

- **Auth (`/api/v1/auth`):** `GET /csrf`, `POST /login`, `POST /logout`, `GET /me`, `POST /change-password`
- **Dashboard (`/api/v1/dashboard`):** `GET /`
- **Students (`/api/v1/students`):** `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/archive`, `PATCH /{id}/restore`, `DELETE /{id}`, `GET /export`
- **Departments (`/api/v1/departments`):** `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/archive`, `DELETE /{id}`
- **Faculty (`/api/v1/faculty`):** `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/archive`, `PATCH /{id}/restore`
- **Courses (`/api/v1/courses`):** `GET /`, `GET /{id}`, `GET /{id}/students`, `POST /`, `PUT /{id}`, `PATCH /{id}/archive`, `PATCH /{id}/restore`
- **Enrollments (`/api/v1/enrollments`):** `GET /`, `GET /student/{studentId}`, `POST /`, `PATCH /{id}/cancel`
- **Attendance (`/api/v1/attendance`):** `POST /mark`, `GET /courses/{courseId}/sessions`, `GET /courses/{courseId}/session`, `GET /courses/{courseId}/summary`, `GET /courses/{courseId}/export`, `GET /students/{studentId}`, `GET /students/{studentId}/summary`
- **Examinations & Grades (`/api/v1/examinations`, `/api/v1/grades`):** `GET /examinations`, `POST /examinations`, `PATCH /examinations/{id}/publish`, `GET /examinations/{id}/grades`, `POST /grades/bulk`, `GET /grades/student/{studentId}`
- **Timetable (`/api/v1/timetable`):** `GET /`, `POST /`, `PUT /{id}`, `DELETE /{id}`
- **Fees (`/api/v1/fees`):** `GET /`, `POST /`, `GET /{feeId}/payments`, `POST /{feeId}/payments`, `GET /export`
- **Announcements & Notifications:** `/api/v1/announcements/**`, `/api/v1/notifications/**`
- **Reports, Users, Activity Logs, Settings & Search:** `/api/v1/reports`, `/api/v1/users`, `/api/v1/activity-logs`, `/api/v1/settings`, `/api/v1/search`
