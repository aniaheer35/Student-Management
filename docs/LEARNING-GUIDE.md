# CampusFlow — Beginner-Friendly Learning Guide (Hinglish)

Ye guide aapko **CampusFlow (Smart Student Management System)** ka har ek part easy aur practical Hinglish mein samjhati hai — taaki aap college lab viva, practical demo, aur technical interviews mein confidently har line explain kar sakein.

---

## 1. Original Lab Experiments vs CampusFlow Upgrade

Sabse pehle ye clear samajh lijiye ki project mein **kya pehle se tha (Lab Experiments 1–9)** aur **kya naya add kiya gaya hai**:

- **Original Lab Project (Experiments 1–9):**
  - `Student.java`, `Course.java`, `StudentRepository.java`, `CourseRepository.java`, `HelloController.java`, `GlobalExceptionHandler.java`, `SecurityConfig.java`, `StudentManagementApplicationTests.java`.
  - Endpoints: `/hello`, `/student`, `/students`, `/students/{id}`, `/students/sort/name`, `/students/page`, `/students/search/...`, `/courses`, `/students/{studentId}/courses`.
  - HTTP Basic Auth (`admin`) se legacy lab routes protect hote hain.

- **CampusFlow Upgrade (New Enterprise Full-Stack Layer):**
  - Separate `frontend/` React + TypeScript + Tailwind CSS dashboard (`http://localhost:5173`).
  - Versioned `/api/v1/**` REST APIs with Service Layer, Request/Response DTOs, Flyway database migrations (`V1` & `V2`), Cookie + CSRF session authentication, RBAC (`ADMIN`, `FACULTY`, `STUDENT`), aur 10+ enterprise modules (Departments, Faculty, Enrollments, Attendance, Exams/Grades, Timetable, Fees, Announcements, Reports, Users, Audit Logs).

---

## 2. Complete System Kaise Kaam Karta Hai?

Sochiye application ek restaurant ki tarah kaam karti hai:
1. **React Frontend (Dining Area / UI):** User button dabata hai ya form bharta hai.
2. **Axios (Waiter):** `frontend/src/services/api.ts` browser se HTTP request lekar Spring Boot backend (`http://localhost:8081`) tak jaata hai. Vite dev proxy `/api/*` requests ko automatically `localhost:8081` pe bhej deta hai.
3. **Spring Security (Security Guard):** `SecurityConfig.java` check karta hai ki user logged in hai ya nahi (`CAMPUSFLOW_SESSION` HttpOnly cookie), CSRF token valid hai ya nahi (`X-XSRF-TOKEN`), aur user ka role (`ROLE_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT`) allowed hai ya nahi.
4. **Controller (Receptionist):** `@RestController` request receive karta hai, `@Valid` se input check karta hai, aur kaam Service ko deta hai.
5. **Service Layer (Manager / Brain):** Yahan asli business rules hote hain — jaise duplicate enrollment rokna, seat capacity check karna, timetable conflict check karna, `BigDecimal` se fee balance nikalna, aur `ActivityLogService` mein audit log likhna.
6. **Repository Layer (Storekeeper):** `JpaRepository` interfaces MySQL se baat karte hain bina SQL likhe (`save`, `findById`, `findAll`, derived queries, aur `@Query`).
7. **JPA / Hibernate & MySQL (Warehouse):** Hibernate Java objects (`@Entity`) ko MySQL rows mein convert karta hai aur wapas Java objects bana kar deta hai.

---

## 3. Core Concepts Explained Simply

### REST API kya hota hai?
REST API HTTP methods use karta hai resources manage karne ke liye:
- `GET` → Data padhne ke liye (e.g., `GET /api/v1/students`)
- `POST` → Naya record banane ke liye (e.g., `POST /api/v1/students`)
- `PUT` / `PATCH` → Existing record update/archive karne ke liye
- `DELETE` → Record delete karne ke liye

### Validation & Exception Handling kaise hota hai?
- Request DTOs (`StudentRequest`, `CreateFeeRequest`, etc.) par `@NotBlank`, `@Email`, `@Min`, `@DecimalMin` annotations lage hain.
- Jab controller mein `@Valid` fail hota hai, Spring `MethodArgumentNotValidException` throw karta hai.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) us error ko pakad kar clean JSON return karta hai (`400 Bad Request` with field messages).
- Agar custom rule fail ho (jaise duplicate enrollment), service `ConflictException` throw karti hai aur `GlobalExceptionHandler` `409 Conflict` return karta hai.

### Authentication & Authorization kaise kaam karta hai?
- **Authentication ("Kaun ho?"):** User `POST /api/v1/auth/login` par username/password bhejta hai. `CustomUserDetailsService` DB se user nikalta hai aur `BCryptPasswordEncoder` password verify karta hai. Pass hone par server `HttpSession` banata hai aur browser ko `HttpOnly` cookie (`CAMPUSFLOW_SESSION`) deta hai — JavaScript (`localStorage`) mein koi password ya token store nahi hota!
- **Authorization ("Kya kar sakte ho?"):** `@PreAuthorize("hasRole('ADMIN')")` endpoint level par role check karta hai. Aur `StudentService` / `FeeService` / `ExaminationService` mein ownership check hota hai taaki ek student URL mein ID badal kar dusre student ka data na dekh sake (`403 Forbidden`).

### Frontend State Management & TanStack Query
- **AuthContext & ThemeContext:** Global logged-in user profile aur Light/Dark theme manage karte hain.
- **TanStack React Query (`useQuery`, `useMutation`):** Server se aaya data cache karta hai, loading/error states deta hai, aur jab koi `POST`/`PUT`/`DELETE` success hota hai toh `queryClient.invalidateQueries(...)` karke UI automatically refresh kar deta hai!
- **React Hook Form + Zod:** Forms ke inputs validate karte hain submit karne se pehle.

### Pagination, Filtering & Dashboard Analytics
- `StudentV1Controller` aur `StudentSpecifications` dynamic SQL `WHERE` conditions banate hain (search, department, semester, status) aur `PageRequest` ke saath MySQL ko `LIMIT` + `OFFSET` bhejte hain.
- `DashboardService` aur `ReportsService` direct database queries se real counts, attendance percentage, grade distribution, aur pending fees calculate karte hain — koi fake numbers hardcoded nahi hain.

---

## 4. Step-by-Step Execution Flows (7 End-to-End Workflows)

### Flow 1: Administrator Logs In
1. **Frontend (`LoginPage.tsx`):** User username/password dalta hai -> Zod validate karta hai -> `AuthContext.login()` call hota hai.
2. **Axios (`api.ts`):** Pehle `GET /api/v1/auth/csrf` se `XSRF-TOKEN` cookie leta hai, phir `POST /api/v1/auth/login` bhejta hai.
3. **Controller (`AuthController.login`):** `LoginRateLimiter` brute-force check karta hai -> `AuthenticationManager` -> `CustomUserDetailsService` DB se `users` table padhta hai aur `BCrypt` verify karta hai -> `HttpSessionSecurityContextRepository` session save karta hai.
4. **DB & Response:** `activity_logs` mein `LOGIN_SUCCESS` save hota hai; response `200 OK` mein `UserProfileDto` aata hai; frontend `/overview` par redirect kar deta hai.

### Flow 2: Administrator Creates a Student
1. **Frontend (`StudentsPage.tsx`):** Admin "Add Student" drawer kholta hai, form submit karta hai -> `saveMutation` `POST /api/v1/students` call karta hai (`X-XSRF-TOKEN` header ke saath).
2. **Security:** Chain 1 session aur `@PreAuthorize("hasRole('ADMIN')")` verify karta hai.
3. **Controller & Service:** `StudentV1Controller.create()` `@Valid StudentRequest` ko `StudentService.create()` mein bhejta hai. Duplicate email/roll check hota hai, `Department` fetch hota hai, `Student` save hota hai, aur `ActivityLogService` log record karta hai.
4. **DB & Response:** `students` table mein row insert hoti hai -> `201 Created` JSON wapas aata hai -> React Query `["students"]` & `["dashboard"]` invalidate karke table aur KPI update kar deta hai!

### Flow 3: Student Enrolls in a Course
1. **Frontend (`EnrollmentsPage.tsx`):** Student/Admin course select karke `POST /api/v1/enrollments` bhejta hai.
2. **Service (`EnrollmentService.enroll`):** `@Transactional` method check karta hai: (a) student khud ko hi enroll kar raha hai (ownership), (b) student & course `ACTIVE` hain, (c) same semester/year mein duplicate enrollment toh nahi (`409 Conflict`), (d) `enrolledCount < maxCapacity` (`409 Conflict` if full).
3. **DB & Response:** `enrollments` table mein row insert hoti hai -> `201 Created` -> UI enrollment list aur course capacity bar update ho jaata hai.

### Flow 4: Faculty Records Attendance
1. **Frontend (`AttendancePage.tsx`):** Faculty apna assigned course aur date select karti hai -> enrolled roster load hota hai (`GET /api/v1/courses/{id}/students`) -> "Mark All Present" ya individual status set karke "Save Attendance" dabati hai -> `POST /api/v1/attendance/mark`.
2. **Service (`AttendanceService.markAttendance`):** Verify karta hai ki logged-in faculty is course ki assigned faculty hai (`403 Forbidden` otherwise). `(course, date)` ke liye `ClassSession` find/create karta hai aur har student ke liye `AttendanceRecord` upsert karta hai (duplicate session-student record kabhi nahi banta).
3. **DB & Response:** `class_sessions` aur `attendance_records` update hote hain -> `200 OK` -> attendance summary aur charts refresh ho jaate hain.

### Flow 5: Faculty Publishes Examination Results
1. **Frontend (`ExaminationsPage.tsx`):** Faculty marks enter karti hai (`POST /api/v1/grades/bulk`) aur phir "Publish" click karti hai (`PATCH /api/v1/examinations/{id}/publish`).
2. **Service (`ExaminationService`):** Marks `0 <= marks <= maxMarks` check karta hai, percentage aur letter grade (`A+`..`F`) aur `passed` calculate karta hai. Publish karne par `resultsPublished = true` set hota hai aur sabhi enrolled students ke user accounts ko `NotificationService` se in-app notification mil jaata hai!
3. **DB & Response:** `grades`, `examinations`, aur `notifications` update hote hain -> Students ab `GradesPage` mein apna result dekh aur print kar sakte hain.

### Flow 6: Administrator Records a Fee Payment
1. **Frontend (`FeesPage.tsx`):** Admin kisi pending/overdue fee par "Record Pay" click karta hai aur amount, payment reference, method bhejta hai (`POST /api/v1/fees/{feeId}/payments`).
2. **Service (`FeeService.recordPayment`):** `BigDecimal` math se check karta hai ki payment `outstandingBalance` se zyada na ho aur `paymentReference` unique ho. `PaymentRecord` save hota hai, `feeRecord.paidAmount` add hota hai, aur status automatically `PAID` / `PARTIALLY_PAID` / `OVERDUE` update hota hai.
3. **DB & Response:** `payment_records` insert + `fee_records` update -> `201 Created` -> Printable receipt mein nayi payment dikh jaati hai.

### Flow 7: Student Views Personal Dashboard
1. **Frontend (`DashboardPage.tsx`):** Login ke baad `GET /api/v1/dashboard` call hota hai.
2. **Service (`DashboardService.buildStudentDashboard`):** `SecurityUtils.getCurrentStudentId()` se sirf logged-in student ki enrollments, attendance records, published grades, pending fees, aur student-targeted announcements fetch hoti hain.
3. **Response & UI:** Sirf us student ke personal KPIs, attendance chart, upcoming exams, aur timetable UI par render hote hain!
