# Enterprise Java Laboratory Experiments 1–9

All original laboratory experiments remain intact and verifiable in CampusFlow.

## Experiment Mapping

| Exp | Title | Source Files & Verification |
| :---: | :--- | :--- |
| **1** | Enterprise Java & Spring Boot Setup | `StudentManagementApplication.java`, `application.properties` (`server.port=8081`), `HelloController.java` (`GET /hello`) |
| **2** | REST APIs & JSON Responses | `Student.java`, `HelloController.java` (`GET /student` returning JSON object) |
| **3** | In-Memory CRUD Operations | *Historical note:* Replaced during Experiment 4 with Spring Data JPA + MySQL (`StudentRepository`). An isolated educational in-memory CRUD example is included below for reference. |
| **4** | MySQL & Spring Data JPA | `StudentRepository.java` (`JpaRepository`), `application.properties`, `GET /students`, `POST /students`, `GET /students/{id}`, `PUT /students/{id}`, `DELETE /students/{id}` |
| **5** | Derived Queries, Pagination & Sorting | `StudentRepository.java` (`findByName`, `findByNameContaining`, `findByEmail`), `HelloController.java` (`GET /students/sort/name`, `GET /students/page`, `GET /students/search/...`) |
| **6** | Student–Course Entity Relationships | `Course.java` (`@ManyToOne`, `@JsonBackReference`), `Student.java` (`@OneToMany`, `@JsonManagedReference`), `CourseRepository.java`, `GET /courses`, `POST /students/{studentId}/courses` |
| **7** | Validation & Exception Handling | `Student.java` (`@NotBlank`, `@Email`), `@Valid` in `HelloController.java`, `GlobalExceptionHandler.java` (`@RestControllerAdvice`, flat field-error map for legacy lab routes) |
| **8** | Manual & Automated API Testing | `StudentManagementApplicationTests.java` (`MockMvc` tests for `contextLoads`, `/hello`, `401`, and `400` validation) |
| **9** | Spring Security | `SecurityConfig.java` (`labCompatibilitySecurityFilterChain` preserving `GET /hello` `permitAll()` + HTTP Basic Auth for legacy lab endpoints) |

## Educational Reference: In-Memory CRUD Pattern (Experiment 3 Context)

In early lab sessions before MySQL integration, CRUD endpoints typically store records in a `ConcurrentHashMap<Integer, Student>` or `List<Student>`:

```java
// Isolated educational reference (not active in production controller)
private final Map<Integer, Student> store = new ConcurrentHashMap<>();
private final AtomicInteger seq = new AtomicInteger(1);

public Student createInMemory(Student s) {
    s.setId(seq.getAndIncrement());
    store.put(s.getId(), s);
    return s;
}
```

In Experiment 4, this in-memory store was migrated to MySQL via `StudentRepository extends JpaRepository<Student, Integer>`.
