# Lab Experiments 1–9 Verification Checklist

Use this checklist when demonstrating the project for Enterprise Java practical evaluation.

## Automated Verification

Run the test suite (isolated H2 in-memory database + Flyway migrations, never alters `studentdb`):

```powershell
.\mvnw.cmd test
```

Verified test cases in `StudentManagementApplicationTests` and `CampusFlowIntegrationTests`:
1. `contextLoads` — Spring Boot context initializes cleanly.
2. `helloEndpointReturnsMessage` — `GET /hello` returns `200 OK` `"Hello, Spring Boot!"` without authentication (Exp. 1 & 9).
3. `unauthenticatedStudentsRequestReturnsUnauthorized` — `GET /students` returns `401 Unauthorized` without Basic Auth (Exp. 9).
4. `invalidStudentDataReturnsBadRequest` — Authenticated `POST /students` with invalid body returns `400 Bad Request` with `$.name` and `$.email` validation messages (Exp. 7 & 8).
5. `legacyLabCrudAndCourseRelationshipRemainCompatible` — Creates a student via `POST /students`, attaches a `Course` via `POST /students/{studentId}/courses` (Exp. 6), and queries `GET /students/page` (Exp. 5).

## Manual `curl` Verification (against running backend on port 8081)

```bash
# Experiment 1 (Public)
curl http://localhost:8081/hello

# Experiment 2 (JSON Object)
curl -u admin:Admin@123 http://localhost:8081/student

# Experiment 4 & 5 (JPA CRUD + Pagination/Sorting)
curl -u admin:Admin@123 "http://localhost:8081/students/page?page=0&size=5"
curl -u admin:Admin@123 http://localhost:8081/students/sort/name

# Experiment 6 (Student-Course One-to-Many)
curl -u admin:Admin@123 http://localhost:8081/courses
```
