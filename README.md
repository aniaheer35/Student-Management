# Student Management System – Enterprise Java Lab

## 1. Project Overview

The Student Management System is a RESTful backend application developed using Java, Spring Boot, Spring Data JPA, Hibernate, and MySQL as part of the Enterprise Java Laboratory course.

The project demonstrates the development of an enterprise Java application, starting from basic Spring Boot concepts and progressing towards database integration, RESTful CRUD operations, entity relationships, input validation, automated testing, and API security.

The application allows users to create, retrieve, update, delete, search, sort, and manage student records along with their associated courses.

This repository covers **Lab Experiments 1–9**. Deployment-related Experiments 10 and 11 are excluded from the scope of this project.

## 2. Project Objectives

- Understand the fundamentals of Enterprise Java and Spring Boot.
- Develop RESTful web services using Spring Boot.
- Implement CRUD operations using HTTP methods.
- Connect a Java application to a MySQL database.
- Understand Object-Relational Mapping using JPA and Hibernate.
- Implement derived queries, pagination, and sorting.
- Establish relationships between database entities.
- Implement input validation and centralized exception handling.
- Perform manual and automated REST API testing.
- Secure REST APIs using Spring Security and Basic Authentication.

## 3. Technologies Used

| Technology         | Purpose                                    |
| ------------------ | ------------------------------------------ |
| Java 21            | Core programming language                  |
| Spring Boot        | Backend application development            |
| Spring Web MVC     | REST API development                       |
| Spring Data JPA    | Database operations                        |
| Hibernate          | Object-Relational Mapping                  |
| MySQL              | Relational database management             |
| Maven              | Dependency management and build automation |
| Jakarta Validation | Input validation                           |
| Jackson            | JSON serialization and deserialization     |
| JUnit 5            | Automated testing                          |
| MockMvc            | REST API testing                           |
| Spring Security    | API authentication                         |
| cURL               | Manual API testing                         |
| IntelliJ IDEA      | Integrated development environment         |
| Git and GitHub     | Version control and source code management |

## 4. Application Features

- Create new student records.
- Retrieve all students or a specific student by ID.
- Update existing student information.
- Delete student records.
- Search students by name and email.
- Search students using partial name matching.
- Sort student records by name.
- Retrieve student records using pagination.
- Associate multiple courses with a student.
- Validate student names and email addresses.
- Return meaningful HTTP error responses.
- Perform automated API testing.
- Protect REST endpoints using Basic Authentication.

## 5. System Architecture

The application follows a layered backend architecture consisting of controllers, repositories, entities, and a relational database.

```text
             Client / cURL / Postman
                       |
                       v
               Spring Security
                       |
                       v
                REST Controller
                       |
                       v
              Repository Layer
                       |
                       v
              JPA / Hibernate
                       |
                       v
                MySQL Database
```

### Architecture Components

**Controller Layer:** Receives HTTP requests, processes input, interacts with repositories, and returns appropriate HTTP responses.

**Repository Layer:** Provides database operations through Spring Data JPA interfaces.

**Entity Layer:** Represents Java objects that are mapped to relational database tables.

**Database Layer:** Stores student and course information permanently using MySQL.

**Security Layer:** Protects API endpoints using HTTP Basic Authentication.

**Exception Handling Layer:** Handles validation errors and returns meaningful error responses.

## 6. Lab Experiments and Implementation

### Experiment 1: Introduction to Enterprise Java and Spring Boot Project Setup

**Aim**

To understand the fundamentals of Enterprise Java, install the required development tools, and create a basic Spring Boot application.

**Implementation Steps**

1. Install Java Development Kit (JDK 21).
2. Install and configure IntelliJ IDEA.
3. Create a Maven-based Spring Boot project using Spring Initializr.
4. Add the required Spring Web dependency.
5. Understand the generated project structure.
6. Configure the application to run on port 8081.
7. Create a basic REST controller using `@RestController`.
8. Implement a GET endpoint using `@GetMapping`.
9. Run the application and verify its response.

**API Endpoint**

```text
GET /hello
```

**Expected Output**

```text
Hello, Spring Boot!
```

**Key Concepts**

- Enterprise Java
- Spring Framework
- Spring Boot
- Maven
- Dependency management
- Embedded web server
- REST controllers
- Spring Boot auto-configuration

**Learning Outcome**

Understanding Spring Boot project initialization, dependency management, application configuration, and basic REST API development.

---

### Experiment 2: Working with REST APIs and JSON Responses

**Aim**

To understand RESTful web services and return Java objects as JSON responses using Spring Boot.

**Implementation Steps**

1. Create a `Student.java` model class.
2. Define student attributes such as ID, name, and email.
3. Implement constructors, getters, and setters.
4. Create a REST endpoint that returns a student object.
5. Understand how Jackson converts Java objects into JSON.
6. Retrieve student information through HTTP GET requests.
7. Verify JSON responses using a browser or API testing tool.

**API Endpoints**

| Method | Endpoint    | Description                       |
| ------ | ----------- | --------------------------------- |
| GET    | `/student`  | Retrieve a sample student object  |
| GET    | `/students` | Retrieve a collection of students |

**Key Concepts**

- RESTful web services
- HTTP requests and responses
- JSON
- Java model classes
- Serialization and deserialization
- `@RestController`
- `@GetMapping`

**Learning Outcome**

Understanding how Java objects are converted into JSON responses and how REST APIs enable communication between clients and servers.

---

### Experiment 3: CRUD Operations Using In-Memory Storage

**Aim**

To implement Create, Read, Update, and Delete operations using REST APIs and an in-memory ArrayList.

**Implementation Steps**

1. Update the Student model with a default constructor, parameterized constructor, getters, and setters.
2. Create an `ArrayList<Student>` inside the controller.
3. Initialize the list with sample student records.
4. Implement GET requests to retrieve student information.
5. Implement POST requests to add new students.
6. Implement PUT requests to update existing students.
7. Implement DELETE requests to remove students.
8. Use `ResponseEntity` to return appropriate HTTP responses.
9. Test all CRUD operations using cURL.
10. Verify that requests for nonexistent students return HTTP 404.

**API Endpoints**

| Method | Endpoint         | Operation              |
| ------ | ---------------- | ---------------------- |
| GET    | `/students`      | Retrieve all students  |
| GET    | `/students/{id}` | Retrieve student by ID |
| POST   | `/students`      | Create a student       |
| PUT    | `/students/{id}` | Update a student       |
| DELETE | `/students/{id}` | Delete a student       |

**Key Concepts**

- CRUD operations
- Java Collections Framework
- ArrayList
- `@RequestBody`
- `@PathVariable`
- `@PostMapping`
- `@PutMapping`
- `@DeleteMapping`
- `ResponseEntity`
- HTTP status codes

**Learning Outcome**

Understanding the implementation of RESTful CRUD operations and temporary in-memory data storage.

The limitation of this approach is that student records are lost when the application stops. This limitation is addressed in Experiment 4 through database integration.

---

### Experiment 4: MySQL Database Integration Using Spring Data JPA

**Aim**

To connect the Spring Boot application to a MySQL database and implement persistent CRUD operations using Spring Data JPA.

**Implementation Steps**

1. Install and configure MySQL Server.
2. Create a database named `studentdb`.
3. Add Spring Data JPA and MySQL Connector/J dependencies to `pom.xml`.
4. Configure database connection properties.
5. Convert the Student model into a JPA entity using `@Entity`.
6. Define the primary key using `@Id`.
7. Create the `StudentRepository` interface by extending `JpaRepository`.
8. Replace the in-memory ArrayList with repository-based operations.
9. Implement persistent CRUD operations.
10. Verify student records in the MySQL database.

**Repository Operations**

| Method         | Purpose                       |
| -------------- | ----------------------------- |
| `findAll()`    | Retrieve all records          |
| `findById()`   | Retrieve a record by ID       |
| `save()`       | Insert or update a record     |
| `deleteById()` | Delete a record               |
| `existsById()` | Check whether a record exists |

**Key Concepts**

- MySQL
- Database persistence
- JDBC connectivity
- Spring Data JPA
- Hibernate
- Object-Relational Mapping (ORM)
- JPA entities
- Primary keys
- Repository interfaces
- Dependency injection

**Learning Outcome**

Understanding how enterprise Java applications communicate with relational databases and perform persistent database operations without manually writing SQL for basic CRUD functionality.

---

### Experiment 5: Derived Query Methods, Pagination and Sorting

**Aim**

To implement advanced data retrieval operations using Spring Data JPA repositories.

**Implementation Steps**

1. Extend the functionality of `StudentRepository`.
2. Define derived query methods for searching students.
3. Implement exact name-based searching.
4. Implement partial name-based searching.
5. Implement email-based searching.
6. Create REST endpoints for search operations.
7. Implement pagination using `Page` and `Pageable`.
8. Implement sorting using the `Sort` class.
9. Verify search, pagination, and sorting responses.

**Derived Query Methods**

```java
List<Student> findByName(String name);

List<Student> findByNameContaining(String keyword);

List<Student> findByEmail(String email);
```

**API Endpoints**

| Method | Endpoint                                   | Description                |
| ------ | ------------------------------------------ | -------------------------- |
| GET    | `/students/search/name/{name}`             | Search by exact name       |
| GET    | `/students/search/name/contains/{keyword}` | Search by partial name     |
| GET    | `/students/search/email/{email}`           | Search by email            |
| GET    | `/students/page?page=0&size=5`             | Retrieve paginated records |
| GET    | `/students/sort/name`                      | Sort students by name      |

**Key Concepts**

- Derived query methods
- Query generation
- Pagination
- Sorting
- `Page`
- `Pageable`
- `Sort`
- Efficient data retrieval

**Learning Outcome**

Understanding how Spring Data JPA generates database queries from repository method names and how pagination and sorting improve the management of large datasets.

---

### Experiment 6: One-to-Many Relationship Between Student and Course

**Aim**

To implement a bidirectional one-to-many relationship between Student and Course entities using JPA.

**Implementation Steps**

1. Create a `Course.java` entity class.
2. Define the primary key and course attributes.
3. Modify the Student entity to maintain a collection of courses.
4. Implement the `@OneToMany` annotation in the Student entity.
5. Implement the `@ManyToOne` annotation in the Course entity.
6. Establish the relationship between student and course records.
7. Create the `CourseRepository` interface.
8. Implement REST endpoints for course management.
9. Handle circular JSON serialization using Jackson annotations.
10. Verify the relationship in the MySQL database.

**Entity Relationship**

```text
+------------------+        +------------------+
|     Student      |        |      Course      |
+------------------+        +------------------+
| id (PK)          |        | id (PK)          |
| name             | 1    N | Course details   |
| email            |--------| student_id (FK)  |
+------------------+        +------------------+
```

One student can have multiple courses, while each course record is associated with one student.

**API Endpoints**

| Method | Endpoint                        | Description                              |
| ------ | ------------------------------- | ---------------------------------------- |
| GET    | `/courses`                      | Retrieve all courses                     |
| POST   | `/students/{studentId}/courses` | Add a course to a student                |
| GET    | `/students/{id}`                | Retrieve student with associated courses |

**Key Concepts**

- Entity relationships
- `@OneToMany`
- `@ManyToOne`
- Primary and foreign keys
- Cascade operations
- Orphan removal
- `@JsonManagedReference`
- `@JsonBackReference`

**Learning Outcome**

Understanding relational database associations and their implementation using JPA annotations, along with handling bidirectional entity relationships in JSON responses.

---

### Experiment 7: Input Validation and Centralized Exception Handling

**Aim**

To improve application reliability by validating incoming student data and implementing centralized exception handling.

**Implementation Steps**

1. Add the Spring Boot validation dependency.
2. Define validation constraints in the Student entity.
3. Use `@NotBlank` to prevent empty names and email addresses.
4. Use `@Email` to validate email formats.
5. Apply `@Valid` to POST and PUT request bodies.
6. Create a `GlobalExceptionHandler` class.
7. Use `@RestControllerAdvice` for centralized exception handling.
8. Use `@ExceptionHandler` to handle validation exceptions.
9. Test the application using valid and invalid student data.
10. Verify that invalid requests do not modify database records.

**Example Invalid Request**

```json
{
  "name": "",
  "email": "invalid-email"
}
```

**Expected Response**

HTTP Status: `400 Bad Request`

```json
{
  "name": "Student name is required",
  "email": "Please provide a valid email address"
}
```

**Key Concepts**

- Jakarta Bean Validation
- `@NotBlank`
- `@Email`
- `@Valid`
- `@RestControllerAdvice`
- `@ExceptionHandler`
- HTTP 400 Bad Request
- Data integrity

**Learning Outcome**

Understanding how to prevent invalid data from entering the database and how centralized exception handling improves API reliability and maintainability.

The final implementation uses database-generated student IDs, so clients are not required to provide a positive ID when creating a student.

---

### Experiment 8: REST API Testing Using cURL and Automated Testing

**Aim**

To verify REST API functionality using cURL and perform automated testing using Spring Boot, JUnit, and MockMvc.

**Implementation Steps**

1. Understand the purpose of REST API testing.
2. Execute GET, POST, PUT, and DELETE requests using cURL.
3. Send JSON request bodies to REST endpoints.
4. Verify CRUD operations against the MySQL database.
5. Test invalid input and validation responses.
6. Verify HTTP response status codes.
7. Create automated test cases using JUnit.
8. Configure MockMvc for testing REST endpoints.
9. Execute automated tests using Maven.
10. Verify application behavior through test results.

**Automated Test Cases in the Final Application**

| Test Case                       | Expected Result            |
| ------------------------------- | -------------------------- |
| Application context loading     | Context loads successfully |
| Hello endpoint                  | HTTP 200 OK                |
| Unauthenticated student request | HTTP 401 Unauthorized      |
| Invalid student data            | HTTP 400 Bad Request       |

**Test Execution Command**

```cmd
mvnw.cmd test
```

**Key Concepts**

- Manual API testing
- cURL
- Automated testing
- JUnit 5
- MockMvc
- `@SpringBootTest`
- `@AutoConfigureMockMvc`
- Assertions
- HTTP response verification

**Learning Outcome**

Understanding how to verify REST API functionality, identify incorrect application behavior, interpret HTTP status codes, and improve software reliability through automated testing.

---

### Experiment 9: REST API Security Using Spring Security

**Aim**

To secure REST API endpoints using Spring Security and HTTP Basic Authentication.

**Implementation Steps**

1. Add the Spring Security dependency to `pom.xml`.
2. Create a `SecurityConfig.java` configuration class.
3. Configure a `SecurityFilterChain`.
4. Enable HTTP Basic Authentication.
5. Configure username and password properties.
6. Allow public access to the GET `/hello` endpoint.
7. Require authentication for all other endpoints.
8. Test protected endpoints without credentials.
9. Test protected endpoints with valid credentials.
10. Verify HTTP 401 and HTTP 200 responses.

**Authentication Behavior**

| Request                                  | Expected Result  |
| ---------------------------------------- | ---------------- |
| GET `/hello` without credentials         | 200 OK           |
| GET `/students` without credentials      | 401 Unauthorized |
| GET `/students` with invalid credentials | 401 Unauthorized |
| GET `/students` with valid credentials   | 200 OK           |

**Key Concepts**

- Spring Security
- Authentication
- Authorization
- HTTP Basic Authentication
- Security filter chain
- Protected REST endpoints
- HTTP 401 Unauthorized

**Learning Outcome**

Understanding how authentication protects enterprise applications from unauthorized access and how Spring Security integrates with RESTful web services.

The security configuration is intended for local laboratory use. Production deployment would require additional security measures, including HTTPS and secure credential management.

## 7. Project Directory Structure

```text
student-management/
│
├── .mvn/
│   └── wrapper/
│
├── src/
│   ├── main/
│   │   ├── java/com/example/ucs067/studentmanagement/
│   │   │   ├── StudentManagementApplication.java
│   │   │   ├── Student.java
│   │   │   ├── Course.java
│   │   │   │
│   │   │   ├── controller/
│   │   │   │   └── HelloController.java
│   │   │   │
│   │   │   ├── repository/
│   │   │   │   ├── StudentRepository.java
│   │   │   │   └── CourseRepository.java
│   │   │   │
│   │   │   ├── exception/
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   │
│   │   │   └── config/
│   │   │       └── SecurityConfig.java
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/com/example/ucs067/studentmanagement/
│           └── StudentManagementApplicationTests.java
│
├── docs/
│   └── LAB-VERIFICATION.md
│
├── application-local.properties.example
├── .gitignore
├── .gitattributes
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## 8. Installation and Setup Instructions

### Prerequisites

Ensure that the following software is installed:

- Java Development Kit (JDK 21)
- IntelliJ IDEA or another Java IDE
- MySQL Server
- Git
- cURL or Postman
- Internet connection for downloading Maven dependencies

The Maven Wrapper is included in the repository, so a separate Maven installation is not mandatory.

### Step 1: Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/enterprise-java-student-management.git

cd enterprise-java-student-management
```

Replace `YOUR_USERNAME` with the GitHub username of the repository owner.

### Step 2: Verify Java Installation

```cmd
java -version
```

Ensure that Java 21 is installed and properly configured.

### Step 3: Create the MySQL Database

Open MySQL Command Line or MySQL Workbench and execute:

```sql
CREATE DATABASE IF NOT EXISTS studentdb;

USE studentdb;
```

Hibernate will create or update the required database tables when the application starts.

### Step 4: Configure Database Credentials

Create a copy of `application-local.properties.example` in the project root directory and rename it to:

```text
application-local.properties
```

Update the database credentials:

```properties
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

The main application configuration includes:

```properties
spring.application.name=student-management
server.port=8081

spring.config.import=optional:file:./application-local.properties

spring.datasource.url=jdbc:mysql://localhost:3306/studentdb

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

Do not commit personal database passwords or private configuration files to GitHub.

### Step 5: Build the Application

Open the terminal in the project root directory.

For Windows:

```cmd
mvnw.cmd clean install
```

For Linux or macOS:

```bash
./mvnw clean install
```

Ensure that MySQL is running before executing the build because the automated tests load the application context.

### Step 6: Run the Application

For Windows:

```cmd
mvnw.cmd spring-boot:run
```

For Linux or macOS:

```bash
./mvnw spring-boot:run
```

Alternatively, open the project in IntelliJ IDEA and run `StudentManagementApplication.java`.

### Step 7: Verify Application Execution

Open the following URL in a browser:

```text
http://localhost:8081/hello
```

Expected response:

```text
Hello, Spring Boot!
```

## 9. REST API Documentation

**Base URL**

```text
http://localhost:8081
```

| HTTP Method | Endpoint                                   | Description                 | Authentication |
| ----------- | ------------------------------------------ | --------------------------- | -------------- |
| GET         | `/hello`                                   | Hello endpoint              | No             |
| GET         | `/student`                                 | Sample student              | Yes            |
| GET         | `/students`                                | Retrieve all students       | Yes            |
| GET         | `/students/{id}`                           | Retrieve student by ID      | Yes            |
| POST        | `/students`                                | Create student              | Yes            |
| PUT         | `/students/{id}`                           | Update student              | Yes            |
| DELETE      | `/students/{id}`                           | Delete student              | Yes            |
| GET         | `/students/search/name/{name}`             | Search by name              | Yes            |
| GET         | `/students/search/name/contains/{keyword}` | Search by partial name      | Yes            |
| GET         | `/students/search/email/{email}`           | Search by email             | Yes            |
| GET         | `/students/page`                           | Retrieve paginated students | Yes            |
| GET         | `/students/sort/name`                      | Sort students by name       | Yes            |
| GET         | `/courses`                                 | Retrieve all courses        | Yes            |
| POST        | `/students/{studentId}/courses`            | Add course to student       | Yes            |

## 10. API Authentication

The application uses HTTP Basic Authentication.

Default local laboratory credentials:

| Field               | Value      |
| ------------------- | ---------- |
| Authentication Type | Basic Auth |
| Username            | admin      |
| Password            | admin123   |

These are demonstration credentials for local testing only. They can be overridden using the `APP_SECURITY_USER` and `APP_SECURITY_PASSWORD` environment variables.

All endpoints except GET `/hello` require authentication.

## 11. API Testing Using cURL

The following commands are intended for Windows Command Prompt and the final secured version of the application.

### Test the Public Endpoint

```cmd
curl -i http://localhost:8081/hello
```

### Retrieve All Students

```cmd
curl -i -u admin:admin123 http://localhost:8081/students
```

### Create a Student

```cmd
curl -i -u admin:admin123 -X POST http://localhost:8081/students -H "Content-Type: application/json" -d "{\"name\":\"Aarav Sharma\",\"email\":\"aarav@example.com\"}"
```

The student ID is automatically generated by the database.

### Retrieve Student by ID

```cmd
curl -i -u admin:admin123 http://localhost:8081/students/1
```

### Update a Student

```cmd
curl -i -u admin:admin123 -X PUT http://localhost:8081/students/1 -H "Content-Type: application/json" -d "{\"name\":\"Aarav Kumar\",\"email\":\"aarav.kumar@example.com\"}"
```

### Delete a Student

```cmd
curl -i -u admin:admin123 -X DELETE http://localhost:8081/students/1
```

Replace `1` with an existing student ID when testing ID-based operations.

### Search Students by Name

```cmd
curl -u admin:admin123 http://localhost:8081/students/search/name/Aarav
```

### Pagination

```cmd
curl -u admin:admin123 "http://localhost:8081/students/page?page=0&size=5"
```

### Sorting

```cmd
curl -u admin:admin123 http://localhost:8081/students/sort/name
```

### Test Invalid Input

```cmd
curl -i -u admin:admin123 -X POST http://localhost:8081/students -H "Content-Type: application/json" -d "{\"name\":\"\",\"email\":\"invalid-email\"}"
```

Expected status: `400 Bad Request`

### Test Unauthorized Access

```cmd
curl -i http://localhost:8081/students
```

Expected status: `401 Unauthorized`

## 12. HTTP Status Codes

| Status Code | Meaning               | Application Usage                |
| ----------- | --------------------- | -------------------------------- |
| 200         | OK                    | Successful API operation         |
| 400         | Bad Request           | Invalid input data               |
| 401         | Unauthorized          | Missing or incorrect credentials |
| 404         | Not Found             | Requested student does not exist |
| 500         | Internal Server Error | Unexpected server-side error     |

## 13. Automated Testing

The project includes automated tests implemented using JUnit and MockMvc.

The tests verify application context initialization, public endpoint functionality, authentication requirements, and invalid student input handling.

Run all tests using:

```cmd
mvnw.cmd test
```

The Maven test report can be found in:

```text
target/surefire-reports/
```

## 14. Overall Learning Outcomes

Through the implementation of Experiments 1–9, this project demonstrates the following learning outcomes:

- Understanding Enterprise Java application development.
- Creating and configuring Spring Boot applications.
- Managing dependencies using Maven.
- Developing RESTful web services.
- Working with HTTP methods and JSON data.
- Implementing CRUD operations using in-memory and persistent storage.
- Integrating MySQL with Spring Boot.
- Understanding JPA, Hibernate, and Object-Relational Mapping.
- Implementing repository-based database operations.
- Developing derived queries, pagination, and sorting.
- Establishing relationships between database entities.
- Applying input validation and centralized exception handling.
- Performing manual and automated REST API testing.
- Implementing authentication using Spring Security.
- Organizing and documenting Java projects using Git and GitHub.

## 15. Project Scope and Limitations

- The application focuses on backend REST API development.
- Student and course records are stored in a MySQL database.
- Authentication is implemented using HTTP Basic Authentication for laboratory purposes.
- The final source code represents the cumulative implementation of Experiments 1–9.
- Earlier in-memory implementations were progressively replaced with database-backed implementations.
- Deployment, Docker containerization, and Experiments 10 and 11 are outside the scope of this laboratory submission.

## 16. Conclusion

The Student Management System demonstrates the progressive development of an enterprise Java backend application using Spring Boot.

The project begins with basic REST API development and extends to persistent database operations, advanced data retrieval, entity relationships, input validation, exception handling, automated testing, and API authentication.

The implementation provides practical exposure to essential enterprise application development concepts and establishes a foundation for developing scalable, maintainable, and secure Java applications.

## 17. References

- [Java Documentation](https://docs.oracle.com/en/java/)
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/)
- [Spring Data JPA Documentation](https://docs.spring.io/spring-data/jpa/reference/)
- [Spring Security Documentation](https://docs.spring.io/spring-security/reference/)
- [MySQL Documentation](https://dev.mysql.com/doc/)
- [Apache Maven Documentation](https://maven.apache.org/guides/)
- [JUnit Documentation](https://junit.org/)
- Enterprise Java Laboratory experiment instructions provided during the course.

## 18. Author

**Name:**&#x20;Anil Kumar Aheer 

**Roll Number:** 12411067 

**Institute:** Indian Institute of Information Technology, Sonipat

**Course:** Enterprise Java Lab-Experiment

**Experiments:** 1–9

**GitHub:** [https://github.com/aniaheer35/Student-Management.git)

---

Developed as part of the Enterprise Java Laboratory coursework for academic and learning purposes.
