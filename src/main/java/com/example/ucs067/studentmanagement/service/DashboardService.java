package com.example.ucs067.studentmanagement.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.response.AnnouncementDto;
import com.example.ucs067.studentmanagement.dto.response.DashboardDto;
import com.example.ucs067.studentmanagement.dto.response.ExaminationDto;
import com.example.ucs067.studentmanagement.dto.response.StudentAttendanceSummaryDto;
import com.example.ucs067.studentmanagement.dto.response.StudentDto;
import com.example.ucs067.studentmanagement.dto.response.TimetableEntryDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.ActivityLog;
import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.entity.FeeRecord;
import com.example.ucs067.studentmanagement.entity.Grade;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import com.example.ucs067.studentmanagement.enums.FeeCategory;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.ActivityLogRepository;
import com.example.ucs067.studentmanagement.repository.AttendanceRecordRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.ExaminationRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.FeeRecordRepository;
import com.example.ucs067.studentmanagement.repository.GradeRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMM yy");

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AcademicCourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final ExaminationRepository examinationRepository;
    private final GradeRepository gradeRepository;
    private final FeeRecordRepository feeRepository;
    private final ActivityLogRepository activityLogRepository;
    private final StudentService studentService;
    private final ExaminationService examinationService;
    private final AnnouncementService announcementService;
    private final TimetableService timetableService;
    private final AttendanceService attendanceService;
    private final ApplicationSettingService settingService;

    public DashboardService(
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            AcademicCourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            AttendanceRecordRepository attendanceRepository,
            ExaminationRepository examinationRepository,
            GradeRepository gradeRepository,
            FeeRecordRepository feeRepository,
            ActivityLogRepository activityLogRepository,
            StudentService studentService,
            ExaminationService examinationService,
            AnnouncementService announcementService,
            TimetableService timetableService,
            AttendanceService attendanceService,
            ApplicationSettingService settingService) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.examinationRepository = examinationRepository;
        this.gradeRepository = gradeRepository;
        this.feeRepository = feeRepository;
        this.activityLogRepository = activityLogRepository;
        this.studentService = studentService;
        this.examinationService = examinationService;
        this.announcementService = announcementService;
        this.timetableService = timetableService;
        this.attendanceService = attendanceService;
        this.settingService = settingService;
    }

    @Transactional(readOnly = true)
    public DashboardDto getDashboard() {
        String role = SecurityUtils.getCurrentPrimaryRole();
        String academicYear = settingService.getCurrentAcademicYear();
        double attendanceThreshold = settingService.getAttendanceThreshold();

        if (SecurityUtils.isStudent()) {
            return buildStudentDashboard(role, academicYear, attendanceThreshold);
        }
        if (SecurityUtils.isFaculty()) {
            return buildFacultyDashboard(role, academicYear, attendanceThreshold);
        }
        return buildAdminDashboard(role, academicYear, attendanceThreshold);
    }

    private DashboardDto buildAdminDashboard(String role, String academicYear, double threshold) {
        long totalStudents = studentRepository.count();
        long activeStudents = studentRepository.countByEnrollmentStatus(EnrollmentStatus.ACTIVE);
        long totalFaculty = facultyRepository.countByEmploymentStatus(FacultyStatus.ACTIVE);
        long activeCourses = courseRepository.countByStatus(RecordStatus.ACTIVE);

        List<AttendanceRecord> recentAttendance = attendanceRepository.findAllInDateRange(
                LocalDate.now().minusDays(90), LocalDate.now().plusDays(1));
        Double avgAttendance = computeAttendanceAverage(recentAttendance);

        List<FeeRecord> allFees = feeRepository.findAllWithStudentDetails();
        BigDecimal pendingFees = allFees.stream()
                .map(f -> f.getTotalAmount().subtract(f.getPaidAmount()).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<DashboardDto.NameValueMetric> monthlyEnrollments = buildMonthlyEnrollmentTrend(
                enrollmentRepository.findAll());
        List<DashboardDto.NameValueMetric> studentsByDept = studentRepository.countActiveByDepartment().stream()
                .map(row -> new DashboardDto.NameValueMetric((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        List<DashboardDto.AttendanceTrendPoint> attendanceTrend = buildAttendanceTrend(recentAttendance);
        List<DashboardDto.NameValueMetric> gradeDistribution = buildGradeDistribution(
                gradeRepository.findAllWithDetails());
        List<DashboardDto.FeeChartPoint> feeCollection = buildFeeCollectionChart(allFees);
        List<DashboardDto.CourseEnrollmentPoint> courseEnrollments = buildCourseEnrollmentPoints(
                courseRepository.findAll().stream().filter(c -> c.getStatus() == RecordStatus.ACTIVE).toList());

        List<StudentDto> recentStudents = studentRepository
                .findAll(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "id")))
                .stream()
                .map(s -> studentService.toDto(s, false))
                .toList();

        List<ExaminationDto> upcomingExams = examinationRepository.findUpcoming(LocalDate.now()).stream()
                .limit(5)
                .map(examinationService::toExamDto)
                .toList();

        List<AnnouncementDto> recentAnnouncements = announcementService.list(null, AnnouncementStatus.PUBLISHED)
                .stream().limit(5).toList();
        List<TimetableEntryDto> upcomingClasses = timetableService.list(null, null, null)
                .stream().limit(6).toList();
        List<ActivityLog> recentLogs = activityLogRepository
                .findAll(PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent();

        List<StudentAttendanceSummaryDto> lowAttendance = computeLowAttendanceStudents(recentAttendance, threshold);

        return new DashboardDto(
                role,
                academicYear,
                new DashboardDto.Kpis(totalStudents, activeStudents, totalFaculty, activeCourses, avgAttendance, pendingFees),
                monthlyEnrollments,
                studentsByDept,
                attendanceTrend,
                gradeDistribution,
                feeCollection,
                courseEnrollments,
                recentStudents,
                upcomingExams,
                recentAnnouncements,
                upcomingClasses,
                recentLogs,
                lowAttendance
        );
    }

    private DashboardDto buildFacultyDashboard(String role, String academicYear, double threshold) {
        Integer facultyId = SecurityUtils.getCurrentFacultyId();
        List<AcademicCourse> assignedCourses = facultyId != null
                ? courseRepository.findByFacultyId(facultyId)
                : List.of();
        Set<Integer> assignedCourseIds = assignedCourses.stream()
                .map(AcademicCourse::getId)
                .collect(Collectors.toSet());

        List<Enrollment> enrollments = assignedCourseIds.isEmpty() ? List.of()
                : enrollmentRepository.findAll().stream()
                .filter(e -> assignedCourseIds.contains(e.getAcademicCourse().getId())
                        && e.getStatus() == CourseEnrollmentStatus.ENROLLED)
                .toList();

        long uniqueStudents = enrollments.stream().map(e -> e.getStudent().getId()).distinct().count();

        List<AttendanceRecord> courseAttendance = attendanceRepository.findAllInDateRange(
                        LocalDate.now().minusDays(90), LocalDate.now().plusDays(1)).stream()
                .filter(r -> assignedCourseIds.contains(r.getClassSession().getAcademicCourse().getId()))
                .toList();
        Double avgAttendance = computeAttendanceAverage(courseAttendance);

        List<Grade> courseGrades = gradeRepository.findAllWithDetails().stream()
                .filter(g -> assignedCourseIds.contains(g.getExamination().getAcademicCourse().getId()))
                .toList();

        List<ExaminationDto> upcomingExams = examinationRepository.findUpcoming(LocalDate.now()).stream()
                .filter(e -> assignedCourseIds.contains(e.getAcademicCourse().getId()))
                .limit(5)
                .map(examinationService::toExamDto)
                .toList();

        return new DashboardDto(
                role,
                academicYear,
                new DashboardDto.Kpis(uniqueStudents, uniqueStudents, 1, assignedCourses.size(), avgAttendance, BigDecimal.ZERO),
                buildMonthlyEnrollmentTrend(enrollments),
                List.of(),
                buildAttendanceTrend(courseAttendance),
                buildGradeDistribution(courseGrades),
                List.of(),
                buildCourseEnrollmentPoints(assignedCourses),
                List.of(),
                upcomingExams,
                announcementService.list(null, AnnouncementStatus.PUBLISHED).stream().limit(5).toList(),
                timetableService.list(null, null, facultyId).stream().limit(6).toList(),
                List.of(),
                computeLowAttendanceStudents(courseAttendance, threshold)
        );
    }

    private DashboardDto buildStudentDashboard(String role, String academicYear, double threshold) {
        Integer studentId = SecurityUtils.getCurrentStudentId();
        List<Enrollment> myEnrollments = studentId != null
                ? enrollmentRepository.findByStudentIdWithDetails(studentId).stream()
                .filter(e -> e.getStatus() == CourseEnrollmentStatus.ENROLLED)
                .toList()
                : List.of();
        Set<Integer> myCourseIds = myEnrollments.stream()
                .map(e -> e.getAcademicCourse().getId())
                .collect(Collectors.toSet());

        List<AttendanceRecord> myAttendance = studentId != null
                ? attendanceRepository.findByStudentIdWithDetails(studentId)
                : List.of();
        Double avgAttendance = computeAttendanceAverage(myAttendance);

        List<FeeRecord> myFees = studentId != null
                ? feeRepository.findByStudentIdWithDetails(studentId)
                : List.of();
        BigDecimal pendingFees = myFees.stream()
                .map(f -> f.getTotalAmount().subtract(f.getPaidAmount()).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Grade> myPublishedGrades = studentId != null
                ? gradeRepository.findPublishedByStudentIdWithDetails(studentId)
                : List.of();

        List<ExaminationDto> upcomingExams = examinationRepository.findUpcoming(LocalDate.now()).stream()
                .filter(e -> myCourseIds.contains(e.getAcademicCourse().getId()))
                .limit(5)
                .map(examinationService::toExamDto)
                .toList();

        return new DashboardDto(
                role,
                academicYear,
                new DashboardDto.Kpis(1, 1, 0, myEnrollments.size(), avgAttendance, pendingFees),
                List.of(),
                List.of(),
                buildAttendanceTrend(myAttendance),
                buildGradeDistribution(myPublishedGrades),
                buildFeeCollectionChart(myFees),
                List.of(),
                List.of(),
                upcomingExams,
                announcementService.list(null, AnnouncementStatus.PUBLISHED).stream().limit(5).toList(),
                timetableService.list(null, null, null).stream().limit(6).toList(),
                List.of(),
                studentId != null && avgAttendance != null && avgAttendance < threshold
                        ? List.of(attendanceService.getStudentSummary(studentId))
                        : List.of()
        );
    }

    private Double computeAttendanceAverage(List<AttendanceRecord> records) {
        if (records.isEmpty()) {
            return null;
        }
        long attended = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.PRESENT
                        || r.getStatus() == AttendanceStatus.LATE
                        || r.getStatus() == AttendanceStatus.EXCUSED)
                .count();
        return Math.round((attended * 1000.0) / records.size()) / 10.0;
    }

    private List<DashboardDto.NameValueMetric> buildMonthlyEnrollmentTrend(List<Enrollment> enrollments) {
        Map<YearMonth, Long> counts = new LinkedHashMap<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            counts.put(now.minusMonths(i), 0L);
        }
        for (Enrollment e : enrollments) {
            if (e.getEnrollmentDate() != null) {
                YearMonth ym = YearMonth.from(e.getEnrollmentDate());
                if (counts.containsKey(ym)) {
                    counts.put(ym, counts.get(ym) + 1);
                }
            }
        }
        return counts.entrySet().stream()
                .map(entry -> new DashboardDto.NameValueMetric(entry.getKey().format(MONTH_FMT), entry.getValue()))
                .toList();
    }

    private List<DashboardDto.AttendanceTrendPoint> buildAttendanceTrend(List<AttendanceRecord> records) {
        Map<LocalDate, List<AttendanceRecord>> byDate = new LinkedHashMap<>();
        records.stream()
                .sorted((a, b) -> a.getClassSession().getSessionDate().compareTo(b.getClassSession().getSessionDate()))
                .forEach(r -> byDate.computeIfAbsent(r.getClassSession().getSessionDate(), k -> new ArrayList<>()).add(r));

        List<LocalDate> dates = new ArrayList<>(byDate.keySet());
        if (dates.size() > 10) {
            dates = dates.subList(dates.size() - 10, dates.size());
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
        List<DashboardDto.AttendanceTrendPoint> result = new ArrayList<>();
        for (LocalDate date : dates) {
            List<AttendanceRecord> dayRecords = byDate.get(date);
            long present = dayRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
            long absent = dayRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
            long late = dayRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
            long excused = dayRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.EXCUSED).count();
            double pct = dayRecords.isEmpty() ? 0.0
                    : Math.round(((present + late + excused) * 1000.0) / dayRecords.size()) / 10.0;
            result.add(new DashboardDto.AttendanceTrendPoint(date.format(fmt), present, absent, late, excused, pct));
        }
        return result;
    }

    private List<DashboardDto.NameValueMetric> buildGradeDistribution(List<Grade> grades) {
        Map<String, Long> buckets = new LinkedHashMap<>();
        for (String grade : List.of("A+", "A", "B+", "B", "C", "D", "F")) {
            buckets.put(grade, 0L);
        }
        for (Grade g : grades) {
            buckets.computeIfPresent(g.getLetterGrade(), (k, v) -> v + 1);
        }
        if (grades.isEmpty()) {
            return List.of();
        }
        return buckets.entrySet().stream()
                .map(e -> new DashboardDto.NameValueMetric(e.getKey(), e.getValue()))
                .toList();
    }

    private List<DashboardDto.FeeChartPoint> buildFeeCollectionChart(List<FeeRecord> fees) {
        if (fees.isEmpty()) {
            return List.of();
        }
        Map<FeeCategory, List<FeeRecord>> grouped = fees.stream()
                .collect(Collectors.groupingBy(FeeRecord::getFeeCategory, LinkedHashMap::new, Collectors.toList()));
        return grouped.entrySet().stream()
                .map(entry -> {
                    BigDecimal collected = entry.getValue().stream()
                            .map(FeeRecord::getPaidAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal pending = entry.getValue().stream()
                            .map(f -> f.getTotalAmount().subtract(f.getPaidAmount()).max(BigDecimal.ZERO))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new DashboardDto.FeeChartPoint(entry.getKey().name(), collected, pending);
                })
                .toList();
    }

    private List<DashboardDto.CourseEnrollmentPoint> buildCourseEnrollmentPoints(List<AcademicCourse> courses) {
        return courses.stream()
                .limit(8)
                .map(c -> new DashboardDto.CourseEnrollmentPoint(
                        c.getCourseCode(),
                        c.getCourseName(),
                        enrollmentRepository.countByAcademicCourseIdAndStatus(
                                c.getId(), CourseEnrollmentStatus.ENROLLED),
                        c.getMaxCapacity()))
                .toList();
    }

    private List<StudentAttendanceSummaryDto> computeLowAttendanceStudents(
            List<AttendanceRecord> records, double threshold) {
        Map<Integer, List<AttendanceRecord>> byStudent = new LinkedHashMap<>();
        for (AttendanceRecord r : records) {
            byStudent.computeIfAbsent(r.getStudent().getId(), k -> new ArrayList<>()).add(r);
        }
        return byStudent.values().stream()
                .map(list -> attendanceService.summarizeStudentRecords(list, threshold))
                .filter(StudentAttendanceSummaryDto::belowThreshold)
                .limit(6)
                .toList();
    }
}
