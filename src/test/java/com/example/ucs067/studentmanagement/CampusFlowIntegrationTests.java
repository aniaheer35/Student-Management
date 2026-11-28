package com.example.ucs067.studentmanagement;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import com.example.ucs067.studentmanagement.entity.Role;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.RoleName;
import com.example.ucs067.studentmanagement.repository.RoleRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.util.CsvUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusFlowIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminBasicAuth() {
        return "Basic " + HttpHeaders.encodeBasicAuth("admin", "admin123", StandardCharsets.UTF_8);
    }

    @BeforeEach
    void setupUsers() {
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN)));
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_STUDENT)));

        if (userRepository.findByUsernameIgnoreCase("testadmin").isEmpty()) {
            User u = new User();
            u.setUsername("testadmin");
            u.setEmail("testadmin@example.com");
            u.setFullName("Test Admin");
            u.setPasswordHash(passwordEncoder.encode("Pass1234!"));
            u.setActive(true);
            u.getRoles().add(adminRole);
            userRepository.save(u);
        }

        if (userRepository.findByUsernameIgnoreCase("teststudent1").isEmpty()) {
            User su = new User();
            su.setUsername("teststudent1");
            su.setEmail("ts1@example.com");
            su.setFullName("Test Student 1");
            su.setPasswordHash(passwordEncoder.encode("Pass1234!"));
            su.setActive(true);
            su.getRoles().add(studentRole);
            User savedUser = userRepository.save(su);

            Student s1 = new Student("Test Student 1", "ts1@example.com");
            s1.setRollNumber("TS001");
            s1.setUser(savedUser);
            studentRepository.save(s1);
        }

        if (studentRepository.findByRollNumber("TS002").isEmpty()) {
            Student s2 = new Student("Test Student 2", "ts2@example.com");
            s2.setRollNumber("TS002");
            studentRepository.save(s2);
        }
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void legacyLabCrudAndCourseRelationshipRemainCompatible() throws Exception {
        MvcResult created = mockMvc.perform(post("/students")
                        .header(HttpHeaders.AUTHORIZATION, adminBasicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Lab Student\",\"email\":\"labstudent@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lab Student"))
                .andReturn();

        String body = created.getResponse().getContentAsString();
        int idStart = body.indexOf("\"id\":") + 5;
        int idEnd = body.indexOf(",", idStart);
        int studentId = Integer.parseInt(body.substring(idStart, idEnd).trim());

        mockMvc.perform(post("/students/" + studentId + "/courses")
                        .header(HttpHeaders.AUTHORIZATION, adminBasicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseName\":\"Enterprise Java\",\"credits\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseName").value("Enterprise Java"));

        mockMvc.perform(get("/students/page?page=0&size=5")
                        .header(HttpHeaders.AUTHORIZATION, adminBasicAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void apiV1RequiresSessionAuthWithoutBasicAuthPopup() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void studentOwnershipAndRoleAuthorizationAreEnforced() throws Exception {
        MockHttpSession studentSession = loginAs("teststudent1", "Pass1234!");

        Student ownStudent = studentRepository.findByRollNumber("TS001").orElseThrow();
        Student otherStudent = studentRepository.findByRollNumber("TS002").orElseThrow();

        // Can view own profile
        mockMvc.perform(get("/api/v1/students/" + ownStudent.getId()).session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rollNumber").value("TS001"));

        // Cannot view another student's profile
        mockMvc.perform(get("/api/v1/students/" + otherStudent.getId()).session(studentSession))
                .andExpect(status().isForbidden());

        // Cannot create department
        mockMvc.perform(post("/api/v1/departments")
                        .session(studentSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"BIO\",\"name\":\"Biotech\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullAcademicWorkflowEnrollmentAttendanceGradesTimetableAndFees() throws Exception {
        MockHttpSession adminSession = loginAs("testadmin", "Pass1234!");

        // 1. Create Department
        MvcResult deptRes = mockMvc.perform(post("/api/v1/departments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CSE99\",\"name\":\"Computer Science Test\",\"headOfDepartment\":\"Dr. Rao\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int deptId = extractId(deptRes.getResponse().getContentAsString());

        // 2. Create Course with capacity 1
        MvcResult courseRes = mockMvc.perform(post("/api/v1/courses")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseCode\":\"CS999\",\"courseName\":\"Distributed Systems\",\"departmentId\":"
                                + deptId + ",\"credits\":4,\"semester\":5,\"academicYear\":\"2026-27\",\"maxCapacity\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        int courseId = extractId(courseRes.getResponse().getContentAsString());

        Student s1 = studentRepository.findByRollNumber("TS001").orElseThrow();
        Student s2 = studentRepository.findByRollNumber("TS002").orElseThrow();

        // 3. Enroll s1 -> succeeds
        mockMvc.perform(post("/api/v1/enrollments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + s1.getId() + ",\"academicCourseId\":" + courseId
                                + ",\"semester\":5,\"academicYear\":\"2026-27\"}"))
                .andExpect(status().isCreated());

        // 4. Duplicate enrollment -> 409 Conflict
        mockMvc.perform(post("/api/v1/enrollments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + s1.getId() + ",\"academicCourseId\":" + courseId
                                + ",\"semester\":5,\"academicYear\":\"2026-27\"}"))
                .andExpect(status().isConflict());

        // 5. Capacity exceeded for s2 -> 409 Conflict
        mockMvc.perform(post("/api/v1/enrollments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + s2.getId() + ",\"academicCourseId\":" + courseId
                                + ",\"semester\":5,\"academicYear\":\"2026-27\"}"))
                .andExpect(status().isConflict());

        // 6. Attendance marking + summary
        mockMvc.perform(post("/api/v1/attendance/mark")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"academicCourseId\":" + courseId + ",\"sessionDate\":\"" + LocalDate.now()
                                + "\",\"topic\":\"Intro\",\"entries\":[{\"studentId\":" + s1.getId()
                                + ",\"status\":\"PRESENT\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("PRESENT"));

        // 7. Exam + Grade validation (over max marks rejected) + valid grade
        MvcResult examRes = mockMvc.perform(post("/api/v1/examinations")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Quiz 1\",\"examType\":\"QUIZ\",\"academicCourseId\":" + courseId
                                + ",\"semester\":5,\"academicYear\":\"2026-27\",\"examDate\":\"" + LocalDate.now()
                                + "\",\"maxMarks\":50,\"passingMarks\":20}"))
                .andExpect(status().isCreated())
                .andReturn();
        int examId = extractId(examRes.getResponse().getContentAsString());

        mockMvc.perform(post("/api/v1/grades/bulk")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examinationId\":" + examId + ",\"entries\":[{\"studentId\":" + s1.getId()
                                + ",\"marksObtained\":55}]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/grades/bulk")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examinationId\":" + examId + ",\"entries\":[{\"studentId\":" + s1.getId()
                                + ",\"marksObtained\":45}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].letterGrade").value("A+"))
                .andExpect(jsonPath("$.data[0].passed").value(true));

        // 8. Timetable conflict detection
        mockMvc.perform(post("/api/v1/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"academicCourseId\":" + courseId + ",\"departmentId\":" + deptId
                                + ",\"semester\":5,\"academicTerm\":\"Fall 2026\",\"dayOfWeek\":\"" + DayOfWeek.MONDAY
                                + "\",\"startTime\":\"" + LocalTime.of(9, 0) + "\",\"endTime\":\"" + LocalTime.of(10, 0)
                                + "\",\"classroom\":\"R-101\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/timetable")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"academicCourseId\":" + courseId + ",\"departmentId\":" + deptId
                                + ",\"semester\":5,\"academicTerm\":\"Fall 2026\",\"dayOfWeek\":\"" + DayOfWeek.MONDAY
                                + "\",\"startTime\":\"" + LocalTime.of(9, 30) + "\",\"endTime\":\"" + LocalTime.of(10, 30)
                                + "\",\"classroom\":\"R-101\"}"))
                .andExpect(status().isConflict());

        // 9. Fee creation + BigDecimal payment + overpayment rejection
        MvcResult feeRes = mockMvc.perform(post("/api/v1/fees")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + s1.getId()
                                + ",\"feeCategory\":\"TUITION\",\"academicYear\":\"2026-27\",\"semester\":5,\"totalAmount\":1000.00,\"dueDate\":\""
                                + LocalDate.now().plusDays(15) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int feeId = extractId(feeRes.getResponse().getContentAsString());

        mockMvc.perform(post("/api/v1/fees/" + feeId + "/payments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1500.00,\"paymentReference\":\"REF-OVER\",\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/fees/" + feeId + "/payments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":400.00,\"paymentReference\":\"REF-OK-1\",\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(400.0));
    }

    @Test
    void csvFormulaInjectionIsSanitized() {
        assertThat(CsvUtils.escapeCell("=CMD('calc')")).isEqualTo("'=CMD('calc')");
        assertThat(CsvUtils.escapeCell("+1+1")).isEqualTo("'+1+1");
        assertThat(CsvUtils.escapeCell("-10")).isEqualTo("'-10");
        assertThat(CsvUtils.escapeCell("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(CsvUtils.escapeCell("Normal Name")).isEqualTo("Normal Name");
    }

    private int extractId(String json) {
        int idx = json.indexOf("\"id\":");
        int start = idx + 5;
        int end = json.indexOf(",", start);
        if (end == -1) {
            end = json.indexOf("}", start);
        }
        return Integer.parseInt(json.substring(start, end).trim());
    }
}
