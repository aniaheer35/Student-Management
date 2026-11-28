package com.example.ucs067.studentmanagement.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.Announcement;
import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import com.example.ucs067.studentmanagement.entity.ClassSession;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.entity.Examination;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.entity.FeeRecord;
import com.example.ucs067.studentmanagement.entity.Grade;
import com.example.ucs067.studentmanagement.entity.Notification;
import com.example.ucs067.studentmanagement.entity.PaymentRecord;
import com.example.ucs067.studentmanagement.entity.Role;
import com.example.ucs067.studentmanagement.entity.TimetableEntry;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.AnnouncementAudience;
import com.example.ucs067.studentmanagement.enums.AnnouncementCategory;
import com.example.ucs067.studentmanagement.enums.AnnouncementPriority;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.ExamType;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import com.example.ucs067.studentmanagement.enums.FeeCategory;
import com.example.ucs067.studentmanagement.enums.FeeStatus;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.enums.RoleName;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.AnnouncementRepository;
import com.example.ucs067.studentmanagement.repository.AttendanceRecordRepository;
import com.example.ucs067.studentmanagement.repository.ClassSessionRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.ExaminationRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.FeeRecordRepository;
import com.example.ucs067.studentmanagement.repository.GradeRepository;
import com.example.ucs067.studentmanagement.repository.NotificationRepository;
import com.example.ucs067.studentmanagement.repository.PaymentRecordRepository;
import com.example.ucs067.studentmanagement.repository.RoleRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.TimetableEntryRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.service.ActivityLogService;
import com.example.ucs067.studentmanagement.service.ExaminationService;
import com.example.ucs067.studentmanagement.service.FeeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Optional, idempotent development-only data seeder.
 * Enabled only when campusflow.seed.enabled=true (e.g., dev profile).
 * Never modifies or deletes pre-existing student rows.
 */
@Component
@ConditionalOnProperty(name = "campusflow.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AcademicCourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassSessionRepository sessionRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final ExaminationRepository examinationRepository;
    private final GradeRepository gradeRepository;
    private final TimetableEntryRepository timetableRepository;
    private final FeeRecordRepository feeRepository;
    private final PaymentRecordRepository paymentRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogService activityLogService;
    private final PasswordEncoder passwordEncoder;

    private final String adminPassword;
    private final String facultyPassword;
    private final String studentPassword;

    public DemoDataSeeder(
            RoleRepository roleRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            FacultyRepository facultyRepository,
            StudentRepository studentRepository,
            AcademicCourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            ClassSessionRepository sessionRepository,
            AttendanceRecordRepository attendanceRepository,
            ExaminationRepository examinationRepository,
            GradeRepository gradeRepository,
            TimetableEntryRepository timetableRepository,
            FeeRecordRepository feeRepository,
            PaymentRecordRepository paymentRepository,
            AnnouncementRepository announcementRepository,
            NotificationRepository notificationRepository,
            ActivityLogService activityLogService,
            PasswordEncoder passwordEncoder,
            @Value("${campusflow.seed.admin-password:}") String adminPassword,
            @Value("${campusflow.seed.faculty-password:}") String facultyPassword,
            @Value("${campusflow.seed.student-password:}") String studentPassword) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.facultyRepository = facultyRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.sessionRepository = sessionRepository;
        this.attendanceRepository = attendanceRepository;
        this.examinationRepository = examinationRepository;
        this.gradeRepository = gradeRepository;
        this.timetableRepository = timetableRepository;
        this.feeRepository = feeRepository;
        this.paymentRepository = paymentRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.activityLogService = activityLogService;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.facultyPassword = facultyPassword;
        this.studentPassword = studentPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0 && userRepository.count() > 0) {
            log.info("CampusFlow demo data already present — skipping seed.");
            return;
        }
        if (!StringUtils.hasText(adminPassword)
                || !StringUtils.hasText(facultyPassword)
                || !StringUtils.hasText(studentPassword)) {
            log.warn("CampusFlow demo seed skipped because demo passwords are not configured.");
            return;
        }

        log.info("Seeding CampusFlow development sample dataset (fictional records only)...");

        Role adminRole = ensureRole(RoleName.ROLE_ADMIN);
        Role facultyRole = ensureRole(RoleName.ROLE_FACULTY);
        Role studentRole = ensureRole(RoleName.ROLE_STUDENT);

        User adminUser = ensureUser("admin", "admin@example.com", "Dr. Vikramaditya Rao", adminPassword, adminRole);

        List<Department> departments = seedDepartments();
        List<Faculty> faculties = seedFaculty(departments, facultyRole);
        List<Student> students = seedStudents(departments, studentRole);
        List<AcademicCourse> courses = seedCourses(departments, faculties);
        seedEnrollments(students, courses);
        seedAttendance(courses, faculties, adminUser);
        seedExaminationsAndGrades(courses, faculties, adminUser);
        seedTimetable(courses);
        seedFeesAndPayments(students, adminUser);
        seedAnnouncementsAndNotifications(departments, adminUser, students, faculties);

        activityLogService.logAs("admin", "ROLE_ADMIN", "DEMO_SEED_COMPLETED", "System", "seed",
                "Initialized CampusFlow development dataset (5 departments, 12 faculty, 60 demo students, 15 courses)");
        log.info("CampusFlow demo dataset seeded successfully.");
    }

    private Role ensureRole(RoleName name) {
        return roleRepository.findByName(name).orElseGet(() -> roleRepository.save(new Role(name)));
    }

    private User ensureUser(String username, String email, String fullName, String rawPass, Role role) {
        return userRepository.findByUsernameIgnoreCase(username).orElseGet(() -> {
            User u = new User();
            u.setUsername(username);
            u.setEmail(email);
            u.setFullName(fullName);
            u.setPasswordHash(passwordEncoder.encode(rawPass));
            u.setActive(true);
            u.getRoles().add(role);
            return userRepository.save(u);
        });
    }

    private List<Department> seedDepartments() {
        String[][] specs = {
                {"CSE", "Computer Science and Engineering", "Algorithms, Systems, AI, and Software Engineering", "Dr. Rajeshwar Iyer"},
                {"IT", "Information Technology", "Enterprise Applications, Cloud Computing, and Networks", "Dr. Sunita Deshmukh"},
                {"ECE", "Electronics and Communication Engineering", "Embedded Systems, VLSI, and Signal Processing", "Dr. Arvind Kulkarni"},
                {"ME", "Mechanical Engineering", "Thermodynamics, Robotics, and Manufacturing Systems", "Dr. Harpreet Gill"},
                {"CE", "Civil Engineering", "Structural Engineering, Smart Cities, and Geotechnics", "Dr. Meenakshi Nair"}
        };
        List<Department> list = new ArrayList<>();
        for (String[] s : specs) {
            Department d = departmentRepository.findByCodeIgnoreCase(s[0]).orElseGet(() -> {
                Department dept = new Department();
                dept.setCode(s[0]);
                dept.setName(s[1]);
                dept.setDescription(s[2]);
                dept.setHeadOfDepartment(s[3]);
                dept.setStatus(RecordStatus.ACTIVE);
                return departmentRepository.save(dept);
            });
            list.add(d);
        }
        return list;
    }

    private List<Faculty> seedFaculty(List<Department> depts, Role facultyRole) {
        String[][] specs = {
                {"FAC-101", "Prof. Ananya Sharma", "faculty.sharma@example.com", "9810011001", "0", "Associate Professor", "Enterprise Java & Distributed Systems", "faculty"},
                {"FAC-102", "Dr. Rajeshwar Iyer", "rajeshwar.iyer@example.com", "9810011002", "0", "Professor", "Database Internals & Cloud", null},
                {"FAC-103", "Dr. Kavita Menon", "kavita.menon@example.com", "9810011003", "0", "Assistant Professor", "Machine Learning", null},
                {"FAC-104", "Dr. Sunita Deshmukh", "sunita.deshmukh@example.com", "9810011004", "1", "Professor", "Web Architecture & Security", null},
                {"FAC-105", "Prof. Rohan Chatterjee", "rohan.chatterjee@example.com", "9810011005", "1", "Assistant Professor", "Cloud DevOps", null},
                {"FAC-106", "Prof. Neha Bansal", "neha.bansal@example.com", "9810011006", "1", "Assistant Professor", "Data Analytics", null},
                {"FAC-107", "Dr. Arvind Kulkarni", "arvind.kulkarni@example.com", "9810011007", "2", "Professor", "VLSI Design", null},
                {"FAC-108", "Prof. Deepika Joshi", "deepika.joshi@example.com", "9810011008", "2", "Associate Professor", "Embedded IoT", null},
                {"FAC-109", "Dr. Harpreet Gill", "harpreet.gill@example.com", "9810011009", "3", "Professor", "Robotics & Control", null},
                {"FAC-110", "Prof. Siddharth Verma", "siddharth.verma@example.com", "9810011010", "3", "Assistant Professor", "CAD/CAM", null},
                {"FAC-111", "Dr. Meenakshi Nair", "meenakshi.nair@example.com", "9810011011", "4", "Professor", "Structural Analysis", null},
                {"FAC-112", "Prof. Pranav Kapoor", "pranav.kapoor@example.com", "9810011012", "4", "Assistant Professor", "Environmental Engineering", null}
        };
        List<Faculty> list = new ArrayList<>();
        for (int i = 0; i < specs.length; i++) {
            String[] s = specs[i];
            int deptIdx = Integer.parseInt(s[4]);
            int offset = i;
            Faculty f = facultyRepository.findByEmployeeCodeIgnoreCase(s[0]).orElseGet(() -> {
                Faculty fac = new Faculty();
                fac.setEmployeeCode(s[0]);
                fac.setFullName(s[1]);
                fac.setEmail(s[2]);
                fac.setPhone(s[3]);
                fac.setDepartment(depts.get(deptIdx));
                fac.setDesignation(s[5]);
                fac.setSpecialization(s[6]);
                fac.setJoiningDate(LocalDate.of(2020 + (offset % 4), 7, 1));
                fac.setEmploymentStatus(FacultyStatus.ACTIVE);
                if (s[7] != null) {
                    User facUser = ensureUser(s[7], s[2], s[1], facultyPassword, facultyRole);
                    fac.setUser(facUser);
                }
                return facultyRepository.save(fac);
            });
            list.add(f);
        }
        return list;
    }

    private List<Student> seedStudents(List<Department> depts, Role studentRole) {
        String[] firstNames = {
                "Aarav", "Vivaan", "Aditya", "Vihaan", "Arjun", "Sai", "Reyansh", "Ayaan", "Krishna", "Ishaan",
                "Ananya", "Diya", "Saanvi", "Aadhya", "Pari", "Myra", "Riya", "Navya", "Ira", "Kavya",
                "Rohan", "Karan", "Nikhil", "Prateek", "Harsh", "Tanvi", "Sneha", "Pooja", "Meera", "Shruti"
        };
        String[] lastNames = {
                "Sharma", "Verma", "Patel", "Gupta", "Singh", "Kumar", "Nair", "Mehta", "Joshi", "Reddy",
                "Kulkarni", "Bhat", "Chopra", "Malhotra", "Bose", "Das", "Menon", "Agarwal", "Rao", "Tiwari"
        };

        List<Student> list = new ArrayList<>();
        for (int i = 1; i <= 60; i++) {
            Department dept = depts.get((i - 1) % depts.size());
            String roll = String.format("CF26%s%03d", dept.getCode(), i);
            String fullName = firstNames[(i - 1) % firstNames.length] + " " + lastNames[(i * 3) % lastNames.length];
            String email = String.format("student%02d.%s@example.com", i, dept.getCode().toLowerCase());
            int semester = ((i - 1) % 6) + 1;
            int idx = i;

            Student student = studentRepository.findByRollNumber(roll).orElseGet(() -> {
                Student s = new Student(fullName, email);
                s.setRollNumber(roll);
                s.setPhone(String.format("98765%05d", 10000 + idx));
                s.setDateOfBirth(LocalDate.of(2004 + (idx % 3), ((idx - 1) % 12) + 1, ((idx - 1) % 27) + 1));
                s.setGender(idx % 2 == 0 ? "Female" : "Male");
                s.setDepartment(dept);
                s.setProgram("B.Tech " + dept.getCode());
                s.setSemester(semester);
                s.setAcademicYear("2026-27");
                s.setAdmissionDate(LocalDate.of(2024, 8, 1));
                s.setAddress("Sector " + (10 + (idx % 20)) + ", Knowledge Park, India");
                s.setGuardianName("Parent of " + fullName);
                s.setGuardianContact(String.format("98111%05d", 20000 + idx));
                s.setEnrollmentStatus(idx > 57 ? EnrollmentStatus.INACTIVE : EnrollmentStatus.ACTIVE);
                if (idx == 1) {
                    User studentUser = ensureUser("student", email, fullName, studentPassword, studentRole);
                    s.setUser(studentUser);
                }
                return studentRepository.save(s);
            });
            list.add(student);
        }
        return list;
    }

    private List<AcademicCourse> seedCourses(List<Department> depts, List<Faculty> faculties) {
        Object[][] specs = {
                {"CS301", "Enterprise Java & Spring Boot", 0, 0, 4, 5, 60},
                {"CS302", "Database Management Systems", 0, 1, 4, 4, 60},
                {"CS401", "Applied Machine Learning", 0, 2, 4, 6, 50},
                {"IT301", "Full-Stack Web Engineering", 1, 3, 4, 5, 60},
                {"IT302", "Cloud Computing & Microservices", 1, 4, 3, 5, 55},
                {"IT401", "Big Data & Analytics", 1, 5, 3, 6, 50},
                {"EC201", "Digital Electronics & Logic", 2, 6, 4, 3, 60},
                {"EC301", "Embedded Systems & IoT", 2, 7, 4, 5, 50},
                {"ME201", "Engineering Thermodynamics", 3, 8, 4, 3, 60},
                {"ME301", "Industrial Robotics", 3, 9, 3, 5, 45},
                {"CE201", "Structural Mechanics", 4, 10, 4, 3, 60},
                {"CE301", "Environmental Systems", 4, 11, 3, 5, 50},
                {"CS201", "Data Structures & Algorithms", 0, 0, 4, 3, 60},
                {"IT201", "Computer Networks", 1, 3, 4, 4, 60},
                {"CS305", "Software Testing & QA", 0, 1, 3, 5, 55}
        };
        List<AcademicCourse> list = new ArrayList<>();
        for (Object[] sp : specs) {
            String code = (String) sp[0];
            AcademicCourse course = courseRepository.findByCourseCodeIgnoreCase(code).orElseGet(() -> {
                AcademicCourse c = new AcademicCourse();
                c.setCourseCode(code);
                c.setCourseName((String) sp[1]);
                c.setDescription("Core curriculum module for " + sp[1]);
                c.setDepartment(depts.get((Integer) sp[2]));
                c.setFaculty(faculties.get((Integer) sp[3]));
                c.setCredits((Integer) sp[4]);
                c.setSemester((Integer) sp[5]);
                c.setAcademicYear("2026-27");
                c.setMaxCapacity((Integer) sp[6]);
                c.setStatus(RecordStatus.ACTIVE);
                return courseRepository.save(c);
            });
            list.add(course);
        }
        return list;
    }

    private void seedEnrollments(List<Student> students, List<AcademicCourse> courses) {
        if (enrollmentRepository.count() > 0) {
            return;
        }
        LocalDate baseDate = LocalDate.now().minusMonths(4);
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            if (s.getEnrollmentStatus() != EnrollmentStatus.ACTIVE) {
                continue;
            }
            for (int cIdx = 0; cIdx < 3; cIdx++) {
                AcademicCourse course = courses.get((i + cIdx * 3) % courses.size());
                var exists = enrollmentRepository.findByStudentIdAndAcademicCourseIdAndSemesterAndAcademicYear(
                        s.getId(), course.getId(), course.getSemester(), course.getAcademicYear());
                if (exists.isEmpty()) {
                    Enrollment e = new Enrollment();
                    e.setStudent(s);
                    e.setAcademicCourse(course);
                    e.setSemester(course.getSemester());
                    e.setAcademicYear(course.getAcademicYear());
                    e.setEnrollmentDate(baseDate.plusMonths(i % 4).plusDays(i % 20));
                    e.setStatus(CourseEnrollmentStatus.ENROLLED);
                    enrollmentRepository.save(e);
                }
            }
        }
    }

    private void seedAttendance(List<AcademicCourse> courses, List<Faculty> faculties, User adminUser) {
        if (sessionRepository.count() > 0) {
            return;
        }
        for (int c = 0; c < 6; c++) {
            AcademicCourse course = courses.get(c);
            List<Enrollment> enrolled = enrollmentRepository.findByCourseIdAndStatusWithStudents(
                    course.getId(), CourseEnrollmentStatus.ENROLLED);
            if (enrolled.isEmpty()) {
                continue;
            }
            for (int w = 5; w >= 1; w--) {
                LocalDate sessionDate = LocalDate.now().minusDays(w * 3L + c);
                ClassSession session = new ClassSession();
                session.setAcademicCourse(course);
                session.setFaculty(course.getFaculty());
                session.setSessionDate(sessionDate);
                session.setTopic("Module " + (6 - w) + ": Core Concepts & Lab Review");
                ClassSession savedSession = sessionRepository.save(session);

                for (int sIdx = 0; sIdx < enrolled.size(); sIdx++) {
                    Student st = enrolled.get(sIdx).getStudent();
                    AttendanceRecord rec = new AttendanceRecord();
                    rec.setClassSession(savedSession);
                    rec.setStudent(st);
                    rec.setMarkedBy(adminUser);
                    int mod = (sIdx + w) % 10;
                    if (sIdx % 7 == 0 && w <= 3) {
                        rec.setStatus(AttendanceStatus.ABSENT);
                    } else if (mod == 0) {
                        rec.setStatus(AttendanceStatus.ABSENT);
                    } else if (mod == 1) {
                        rec.setStatus(AttendanceStatus.LATE);
                    } else if (mod == 2) {
                        rec.setStatus(AttendanceStatus.EXCUSED);
                    } else {
                        rec.setStatus(AttendanceStatus.PRESENT);
                    }
                    attendanceRepository.save(rec);
                }
            }
        }
    }

    private void seedExaminationsAndGrades(List<AcademicCourse> courses, List<Faculty> faculties, User adminUser) {
        if (examinationRepository.count() > 0) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            AcademicCourse course = courses.get(i);
            Examination midTerm = new Examination();
            midTerm.setName("Mid-Semester Examination");
            midTerm.setExamType(ExamType.MID_SEMESTER);
            midTerm.setAcademicCourse(course);
            midTerm.setSemester(course.getSemester());
            midTerm.setAcademicYear(course.getAcademicYear());
            midTerm.setExamDate(LocalDate.now().minusDays(15 - i));
            midTerm.setMaxMarks(new BigDecimal("100.00"));
            midTerm.setPassingMarks(new BigDecimal("40.00"));
            midTerm.setWeightage(new BigDecimal("30.00"));
            midTerm.setResultsPublished(true);
            Examination savedMid = examinationRepository.save(midTerm);

            List<Enrollment> enrolled = enrollmentRepository.findByCourseIdAndStatusWithStudents(
                    course.getId(), CourseEnrollmentStatus.ENROLLED);
            for (int sIdx = 0; sIdx < enrolled.size(); sIdx++) {
                Student st = enrolled.get(sIdx).getStudent();
                int score = 38 + ((sIdx * 13 + i * 7) % 60);
                BigDecimal marks = BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
                Grade g = new Grade();
                g.setExamination(savedMid);
                g.setStudent(st);
                g.setMarksObtained(marks);
                g.setPercentage(marks);
                g.setLetterGrade(ExaminationService.computeLetterGrade(marks));
                g.setPassed(marks.compareTo(savedMid.getPassingMarks()) >= 0);
                g.setGradedBy(adminUser);
                gradeRepository.save(g);
            }

            // Upcoming End-Semester exam
            Examination endTerm = new Examination();
            endTerm.setName("End-Semester Final Examination");
            endTerm.setExamType(ExamType.END_SEMESTER);
            endTerm.setAcademicCourse(course);
            endTerm.setSemester(course.getSemester());
            endTerm.setAcademicYear(course.getAcademicYear());
            endTerm.setExamDate(LocalDate.now().plusDays(12 + i * 2L));
            endTerm.setMaxMarks(new BigDecimal("100.00"));
            endTerm.setPassingMarks(new BigDecimal("40.00"));
            endTerm.setWeightage(new BigDecimal("70.00"));
            endTerm.setResultsPublished(false);
            examinationRepository.save(endTerm);
        }
    }

    private void seedTimetable(List<AcademicCourse> courses) {
        if (timetableRepository.count() > 0) {
            return;
        }
        DayOfWeek[] days = {DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY};
        LocalTime[] starts = {LocalTime.of(9, 0), LocalTime.of(10, 30), LocalTime.of(13, 30), LocalTime.of(15, 0)};
        for (int i = 0; i < Math.min(10, courses.size()); i++) {
            AcademicCourse c = courses.get(i);
            DayOfWeek day = days[i % days.length];
            LocalTime start = starts[(i / days.length) % starts.length];
            TimetableEntry t = new TimetableEntry();
            t.setAcademicCourse(c);
            t.setFaculty(c.getFaculty());
            t.setDepartment(c.getDepartment());
            t.setSemester(c.getSemester());
            t.setAcademicTerm("Fall 2026");
            t.setDayOfWeek(day);
            t.setStartTime(start);
            t.setEndTime(start.plusMinutes(60));
            t.setClassroom("LH-" + (101 + i));
            timetableRepository.save(t);
        }
    }

    private void seedFeesAndPayments(List<Student> students, User adminUser) {
        if (feeRepository.count() > 0) {
            return;
        }
        for (int i = 0; i < Math.min(24, students.size()); i++) {
            Student s = students.get(i);
            FeeCategory cat = FeeCategory.values()[i % FeeCategory.values().length];
            BigDecimal total = switch (cat) {
                case TUITION -> new BigDecimal("55000.00");
                case HOSTEL -> new BigDecimal("28000.00");
                case EXAMINATION -> new BigDecimal("2500.00");
                case LIBRARY -> new BigDecimal("1500.00");
                case OTHER -> new BigDecimal("3000.00");
            };
            BigDecimal paid = switch (i % 4) {
                case 0 -> total;
                case 1 -> total.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
                default -> BigDecimal.ZERO;
            };
            LocalDate dueDate = (i % 4 == 3) ? LocalDate.now().minusDays(10) : LocalDate.now().plusDays(20);

            FeeRecord fee = new FeeRecord();
            fee.setStudent(s);
            fee.setFeeCategory(cat);
            fee.setAcademicYear("2026-27");
            fee.setSemester(s.getSemester() != null ? s.getSemester() : 1);
            fee.setTotalAmount(total);
            fee.setPaidAmount(paid);
            fee.setDueDate(dueDate);
            fee.setStatus(FeeService.computeStatus(total, paid, dueDate));
            fee.setNotes("Semester academic fee schedule");
            FeeRecord savedFee = feeRepository.save(fee);

            if (paid.compareTo(BigDecimal.ZERO) > 0) {
                PaymentRecord p = new PaymentRecord();
                p.setFeeRecord(savedFee);
                p.setAmount(paid);
                p.setPaymentReference(String.format("CF-RCPT-2026-%04d", i + 1));
                p.setPaymentMethod(i % 2 == 0 ? "Bank Transfer" : "UPI");
                p.setPaymentDate(LocalDate.now().minusDays(5));
                p.setRecordedBy(adminUser);
                p.setNotes("Verified office receipt");
                paymentRepository.save(p);
            }
        }
    }

    private void seedAnnouncementsAndNotifications(
            List<Department> depts,
            User adminUser,
            List<Student> students,
            List<Faculty> faculties) {
        if (announcementRepository.count() == 0) {
            Announcement a1 = new Announcement();
            a1.setTitle("End-Semester Examination Schedule Published");
            a1.setDescription("End-semester examinations commence next month. Students should verify enrolled courses and maintain at least 75% attendance.");
            a1.setCategory(AnnouncementCategory.EXAMINATION);
            a1.setPriority(AnnouncementPriority.HIGH);
            a1.setTargetAudience(AnnouncementAudience.ALL);
            a1.setCreatedBy(adminUser);
            a1.setPublishDate(LocalDate.now().minusDays(2));
            a1.setStatus(AnnouncementStatus.PUBLISHED);
            announcementRepository.save(a1);

            Announcement a2 = new Announcement();
            a2.setTitle("Enterprise Java Lab Project Review");
            a2.setDescription("Students of CSE & IT must demonstrate Experiments 1–9 alongside their CampusFlow full-stack integration.");
            a2.setCategory(AnnouncementCategory.ACADEMIC);
            a2.setPriority(AnnouncementPriority.NORMAL);
            a2.setTargetAudience(AnnouncementAudience.STUDENTS);
            a2.setDepartment(depts.get(0));
            a2.setCreatedBy(adminUser);
            a2.setPublishDate(LocalDate.now().minusDays(1));
            a2.setStatus(AnnouncementStatus.PUBLISHED);
            announcementRepository.save(a2);

            Announcement a3 = new Announcement();
            a3.setTitle("Faculty Grade Submission Window");
            a3.setDescription("All faculty members are requested to finalize Mid-Semester marks and publish results via CampusFlow.");
            a3.setCategory(AnnouncementCategory.ADMINISTRATIVE);
            a3.setPriority(AnnouncementPriority.URGENT);
            a3.setTargetAudience(AnnouncementAudience.FACULTY);
            a3.setCreatedBy(adminUser);
            a3.setPublishDate(LocalDate.now());
            a3.setStatus(AnnouncementStatus.PUBLISHED);
            announcementRepository.save(a3);
        }

        if (notificationRepository.count() == 0) {
            Notification n = new Notification();
            n.setUser(adminUser);
            n.setTitle("CampusFlow System Ready");
            n.setMessage("Development sample dataset has been initialized across all academic modules.");
            n.setType("SYSTEM");
            n.setLink("/overview");
            notificationRepository.save(n);

            students.stream().filter(s -> s.getUser() != null).findFirst().ifPresent(s -> {
                Notification sn = new Notification();
                sn.setUser(s.getUser());
                sn.setTitle("Mid-Semester Results Published");
                sn.setMessage("Your Mid-Semester examination grades are now available in Grades & Results.");
                sn.setType("EXAM_RESULT");
                sn.setLink("/grades");
                notificationRepository.save(sn);
            });

            faculties.stream().filter(f -> f.getUser() != null).findFirst().ifPresent(f -> {
                Notification fn = new Notification();
                fn.setUser(f.getUser());
                fn.setTitle("Course Roster Active");
                fn.setMessage("Your assigned courses and attendance rosters are ready for the 2026-27 session.");
                fn.setType("ANNOUNCEMENT");
                fn.setLink("/attendance");
                notificationRepository.save(fn);
            });
        }
    }
}
