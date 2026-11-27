# Student Management System (Spring Boot)

A RESTful **Student Management System** backend built with **Spring Boot**, **Spring Data JPA**, **MySQL**, **Bean Validation**, **Spring Security**, and **JUnit 5 / MockMvc**. This repository contains the complete implementation of **Experiments 1–9**.

---

## Tech Stack

- **Java:** 21
- **Framework:** Spring Boot 4.1.1
- **Web:** Spring Web MVC (`spring-boot-starter-webmvc`)
- **Persistence:** Spring Data JPA (`spring-boot-starter-data-jpa`) & Hibernate
- **Database:** MySQL (`mysql-connector-j`)
- **Validation:** Jakarta Bean Validation (`spring-boot-starter-validation`)
- **Security:** Spring Security (`spring-boot-starter-security`) with HTTP Basic Authentication
- **Testing:** JUnit 5 & Spring MockMvc (`spring-boot-starter-webmvc-test`)
- **Build Tool:** Maven (via Maven Wrapper `mvnw` / `mvnw.cmd`)

---

## Project Structure

```text
student-management/
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
└── src/
    ├── main/
    │   ├── java/com/example/ucs067/studentmanagement/
    │   │   ├── StudentManagementApplication.java       # Application entry point
    │   │   ├── Student.java                            # Student JPA entity & validation rules
    │   │   ├── Course.java                             # Course JPA entity (Many-to-One)
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java                 # Spring Security filter chain
    │   │   ├── controller/
    │   │   │   └── HelloController.java                # REST API endpoints
    │   │   ├── exception/
    │   │   │   └── GlobalExceptionHandler.java         # Global validation exception handler
    │   │   └── repository/
    │   │       ├── StudentRepository.java              # JPA repository & derived queries
    │   │       └── CourseRepository.java               # Course JPA repository
    │   └── resources/
    │       └── application.properties                  # Server, DB, JPA & Security config
    └── test/
        └── java/com/example/ucs067/studentmanagement/
            └── StudentManagementApplicationTests.java  # Integration & MockMvc tests
```

---

## Implementation Steps (Experiments 1–9)

### Experiment 1: Spring Boot Project Setup & Basic REST Endpoint
- Initialized the Maven Spring Boot project with Java 21 (`StudentManagementApplication.java`).
- Configured the application name and server port (`server.port=8081`) in `src/main/resources/application.properties`.
- Created `HelloController` annotated with `@RestController` and added a `GET /hello` endpoint returning `"Hello, Spring Boot!"`.

### Experiment 2: Returning JSON Objects from REST Endpoints
- Created the `Student` class with `name` and `email` fields, constructors, and getters/setters.
- Added `GET /student` in `HelloController` to return a `Student` object automatically serialized to JSON by Jackson.

### Experiment 3: MySQL Integration & Spring Data JPA
- Added `spring-boot-starter-data-jpa` and `mysql-connector-j` dependencies in `pom.xml`.
- Annotated `Student` with `@Entity` and `@Table(name = "students")`, with an auto-generated primary key (`@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`).
- Created `StudentRepository` extending `JpaRepository<Student, Integer>`.
- Configured MySQL datasource properties and Hibernate DDL auto-update (`spring.jpa.hibernate.ddl-auto=update`) in `application.properties`.
- Added `GET /students` and `POST /students` endpoints using constructor-injected `StudentRepository`.

### Experiment 4: Complete CRUD Operations
- Implemented `GET /students/{id}` returning `200 OK` with the student or `404 Not Found` via `ResponseEntity`.
- Implemented `PUT /students/{id}` to update an existing student's `name` and `email`.
- Implemented `DELETE /students/{id}` to check existence (`existsById`) and remove the record (`deleteById`).

### Experiment 5: Sorting, Pagination & Derived Query Methods
- Added `GET /students/sort/name` using `Sort.by("name")`.
- Added `GET /students/page` accepting Spring Data `Pageable` parameters (`page`, `size`, `sort`) and returning `Page<Student>`.
- Defined custom Spring Data JPA derived query methods in `StudentRepository`:
  - `findByName(String name)`
  - `findByNameContaining(String keyword)`
  - `findByEmail(String email)`
- Exposed corresponding search endpoints under `/students/search/...`.

### Experiment 6: Entity Relationships (`@OneToMany` & `@ManyToOne`)
- Created the `Course` entity (`id`, `courseName`, `credits`, `student`) and `CourseRepository`.
- Configured a bidirectional relationship:
  - `Student` has `@OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)` with `@JsonManagedReference`.
  - `Course` has `@ManyToOne` with `@JsonBackReference` to prevent infinite JSON recursion during serialization.
- Added `GET /courses` and `POST /students/{studentId}/courses` to enroll a student in courses.

### Experiment 7: Bean Validation & Global Exception Handling
- Added `spring-boot-starter-validation` to `pom.xml`.
- Added validation constraints on `Student`:
  - `@NotBlank(message = "Student name is required")` on `name`
  - `@NotBlank(message = "Student email is required")` and `@Email(message = "Please provide a valid email address")` on `email`
- Annotated `@RequestBody` parameters in `POST /students` and `PUT /students/{id}` with `@Valid`.
- Created `GlobalExceptionHandler` with `@RestControllerAdvice` and `@ExceptionHandler(MethodArgumentNotValidException.class)` to return structured `400 Bad Request` JSON field-error maps.

### Experiment 8: Automated Testing with JUnit 5 & MockMvc
- Added `spring-boot-starter-webmvc-test` and configured `@SpringBootTest` + `@AutoConfigureMockMvc` in `StudentManagementApplicationTests`.
- Implemented automated tests verifying:
  - Application context startup (`contextLoads`)
  - Public `GET /hello` response (`helloEndpointReturnsMessage`)
  - Unauthorized access protection on `GET /students` (`unauthenticatedStudentsRequestReturnsUnauthorized`)
  - Validation error response (`400 Bad Request` + JSON error fields) on invalid `POST /students` payloads (`invalidStudentDataReturnsBadRequest`)

### Experiment 9: Securing REST APIs with Spring Security
- Added `spring-boot-starter-security` to `pom.xml`.
- Created `SecurityConfig` (`@Configuration`) defining a `SecurityFilterChain` bean:
  - Permits unauthenticated `GET /hello` requests (`permitAll()`).
  - Requires authentication (`authenticated()`) for all other endpoints.
  - Enables HTTP Basic Authentication (`httpBasic(withDefaults())`) and disables CSRF for stateless REST testing.
- Configured default credentials (`spring.security.user.name` / `spring.security.user.password`) in `application.properties`.

---

## API Endpoints

> **Note:** All endpoints except `GET /hello` require HTTP Basic Authentication (default username: `admin`, password: `admin123`).

| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :---: | :--- |
| `GET` | `/hello` | No | Health/greeting endpoint |
| `GET` | `/student` | Yes | Returns a sample `Student` JSON object |
| `GET` | `/students` | Yes | List all students |
| `GET` | `/students/{id}` | Yes | Get a student by ID |
| `POST` | `/students` | Yes | Create a new student (validated) |
| `PUT` | `/students/{id}` | Yes | Update an existing student (validated) |
| `DELETE` | `/students/{id}` | Yes | Delete a student by ID |
| `GET` | `/students/sort/name` | Yes | List students sorted by name |
| `GET` | `/students/page?page=0&size=5` | Yes | Paginated list of students |
| `GET` | `/students/search/name/{name}` | Yes | Find students by exact name |
| `GET` | `/students/search/name/contains/{keyword}` | Yes | Search students by name substring |
| `GET` | `/students/search/email/{email}` | Yes | Find students by email |
| `GET` | `/courses` | Yes | List all courses |
| `POST` | `/students/{studentId}/courses` | Yes | Add a course to a student |

---

## Instructions for Running the Application

### 1. Prerequisites
- **Java Development Kit (JDK) 21**
- **MySQL Server** running on `localhost:3306`
- **Git** (optional, for cloning)

### 2. Create the MySQL Database
Log in to MySQL and create the database:
```sql
CREATE DATABASE IF NOT EXISTS studentdb;
```

### 3. Configure Credentials
`src/main/resources/application.properties` reads credentials from environment variables (with safe defaults) and optionally imports `application-local.properties` (which is git-ignored so secrets are never committed).

Set your MySQL credentials using **either** approach:

- **Option A — Environment variables (PowerShell):**
  ```powershell
  $env:DB_USERNAME="root"
  $env:DB_PASSWORD="your_mysql_password"
  ```
- **Option B — Local properties file (git-ignored):**
  Create `application-local.properties` in the project root:
  ```properties
  spring.datasource.username=root
  spring.datasource.password=your_mysql_password
  ```

Optional security overrides:
- `APP_SECURITY_USER` (default: `admin`)
- `APP_SECURITY_PASSWORD` (default: `admin123`)

### 4. Run the Application
Using the Maven Wrapper:

- **Windows (PowerShell / CMD):**
  ```powershell
  .\mvnw.cmd spring-boot:run
  ```
- **Linux / macOS:**
  ```bash
  ./mvnw spring-boot:run
  ```

The server starts on `http://localhost:8081`.

### 5. Run the Tests
Ensure MySQL is running and credentials are configured, then run:
```powershell
.\mvnw.cmd test
```

### 6. Example `curl` Requests

- **Public endpoint:**
  ```bash
  curl http://localhost:8081/hello
  ```
- **Create a student (authenticated):**
  ```bash
  curl -u admin:admin123 -X POST http://localhost:8081/students \
    -H "Content-Type: application/json" \
    -d '{"name":"Anil Kumar","email":"anil@example.com"}'
  ```
- **Get all students (authenticated):**
  ```bash
  curl -u admin:admin123 http://localhost:8081/students
  ```
- **Add a course to student ID 1:**
  ```bash
  curl -u admin:admin123 -X POST http://localhost:8081/students/1/courses \
    -H "Content-Type: application/json" \
    -d '{"courseName":"Spring Boot","credits":4}'
  ```

---

## Key Concepts & Learning Outcomes

Through completing Experiments 1–9, the following backend engineering concepts and skills were practiced and achieved:

1. **Spring Boot Auto-Configuration & Dependency Injection:** Understanding `@SpringBootApplication`, component scanning, IoC container management, and constructor-based dependency injection.
2. **RESTful API Design:** Designing resource-oriented endpoints with `@RestController`, HTTP method mappings (`@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`), `@PathVariable`, `@RequestBody`, and proper HTTP status codes via `ResponseEntity`.
3. **ORM & Relational Persistence with Spring Data JPA:** Mapping Java entities to MySQL tables, auto-generating schemas with Hibernate, and leveraging `JpaRepository` for CRUD without boilerplate SQL.
4. **Querying, Sorting & Pagination:** Writing derived query methods (`findBy...`) and implementing scalable data retrieval using `Sort` and `Pageable`.
5. **Entity Relationships & Serialization Control:** Modeling `@OneToMany` / `@ManyToOne` associations with cascading and orphan removal, and preventing circular JSON serialization using `@JsonManagedReference` and `@JsonBackReference`.
6. **Input Validation & Centralized Error Handling:** Enforcing request integrity using Jakarta Bean Validation annotations (`@NotBlank`, `@Email`, `@Valid`) and centralizing error responses with `@RestControllerAdvice` and `@ExceptionHandler`.
7. **Automated Integration Testing:** Writing repeatable API tests with JUnit 5, `@SpringBootTest`, and `MockMvc` to verify endpoints, validation responses, and access control.
8. **API Security Fundamentals:** Protecting REST endpoints using Spring Security's `SecurityFilterChain`, configuring route-level authorization (`permitAll` vs `authenticated`), and enforcing HTTP Basic Authentication.
