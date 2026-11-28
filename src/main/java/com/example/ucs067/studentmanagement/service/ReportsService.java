package com.example.ucs067.studentmanagement.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.example.ucs067.studentmanagement.dto.response.DashboardDto;
import com.example.ucs067.studentmanagement.dto.response.ReportsDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.entity.FeeRecord;
import com.example.ucs067.studentmanagement.entity.Grade;
import com.example.ucs067.studentmanagement.entity.TimetableEntry;
import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import com.example.ucs067.studentmanagement.enums.FeeCategory;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.AttendanceRecordRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.FeeRecordRepository;
import com.example.ucs067.studentmanagement.repository.GradeRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.TimetableEntryRepository;
import com.example.ucs067.studentmanagement.util.CsvUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ReportsService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AcademicCourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final FeeRecordRepository feeRepository;
    private final TimetableEntryRepository timetableRepository;

    public ReportsService(
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            AcademicCourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            AttendanceRecordRepository attendanceRepository,
            GradeRepository gradeRepository,
            FeeRecordRepository feeRepository,
            TimetableEntryRepository timetableRepository) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeRepository = gradeRepository;
        this.feeRepository = feeRepository;
        this.timetableRepository = timetableRepository;
    }

    @Transactional(readOnly = true)
    public ReportsDto generateReports(
            Integer departmentId,
            Integer semester,
            String academicYear,
            LocalDate startDate,
            LocalDate endDate) {

        LocalDate start = startDate != null ? startDate : LocalDate.now().minusMonths(6);
        LocalDate end = endDate != null ? endDate : LocalDate.now().plusDays(1);

        List<AcademicCourse> filteredCourses = courseRepository.findAll().stream()
                .filter(c -> c.getStatus() == RecordStatus.ACTIVE)
                .filter(c -> departmentId == null || c.getDepartment().getId().equals(departmentId))
                .filter(c -> semester == null || c.getSemester().equals(semester))
                .filter(c -> !StringUtils.hasText(academicYear) || c.getAcademicYear().equalsIgnoreCase(academicYear.trim()))
                .toList();

        long totalStudents = studentRepository.findAll().stream()
                .filter(s -> departmentId == null || (s.getDepartment() != null && s.getDepartment().getId().equals(departmentId)))
                .filter(s -> semester == null || semester.equals(s.getSemester()))
                .count();

        long totalEnrollments = filteredCourses.stream()
                .mapToLong(c -> enrollmentRepository.countByAcademicCourseIdAndStatus(
                        c.getId(), CourseEnrollmentStatus.ENROLLED))
                .sum();

        List<AttendanceRecord> attendance = attendanceRepository.findAllInDateRange(start, end).stream()
                .filter(r -> departmentId == null
                        || r.getClassSession().getAcademicCourse().getDepartment().getId().equals(departmentId))
                .toList();

        Double averageAttendance = attendance.isEmpty() ? null
                : Math.round((attendance.stream().filter(this::isAttended).count() * 1000.0) / attendance.size()) / 10.0;

        List<Grade> grades = gradeRepository.findAllWithDetails().stream()
                .filter(g -> departmentId == null
                        || g.getExamination().getAcademicCourse().getDepartment().getId().equals(departmentId))
                .filter(g -> semester == null || g.getExamination().getSemester().equals(semester))
                .toList();

        Double passPct = grades.isEmpty() ? null
                : Math.round((grades.stream().filter(Grade::isPassed).count() * 1000.0) / grades.size()) / 10.0;

        List<FeeRecord> fees = feeRepository.findAllWithStudentDetails().stream()
                .filter(f -> departmentId == null
                        || (f.getStudent().getDepartment() != null && f.getStudent().getDepartment().getId().equals(departmentId)))
                .filter(f -> semester == null || f.getSemester().equals(semester))
                .toList();

        BigDecimal totalBilled = fees.stream().map(FeeRecord::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCollected = fees.stream().map(FeeRecord::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = totalBilled.subtract(totalCollected).max(BigDecimal.ZERO);

        List<DashboardDto.NameValueMetric> deptDistribution = studentRepository.countActiveByDepartment().stream()
                .map(row -> new DashboardDto.NameValueMetric((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        List<DashboardDto.CourseEnrollmentPoint> courseEnrollmentReport = filteredCourses.stream()
                .map(c -> new DashboardDto.CourseEnrollmentPoint(
                        c.getCourseCode(),
                        c.getCourseName(),
                        enrollmentRepository.countByAcademicCourseIdAndStatus(
                                c.getId(), CourseEnrollmentStatus.ENROLLED),
                        c.getMaxCapacity()))
                .toList();

        Map<Integer, List<AttendanceRecord>> attByCourse = attendance.stream()
                .collect(Collectors.groupingBy(r -> r.getClassSession().getAcademicCourse().getId()));
        List<ReportsDto.CourseAttendanceReport> courseAttendanceReport = filteredCourses.stream()
                .map(c -> {
                    List<AttendanceRecord> list = attByCourse.getOrDefault(c.getId(), List.of());
                    double pct = list.isEmpty() ? 0.0
                            : Math.round((list.stream().filter(this::isAttended).count() * 1000.0) / list.size()) / 10.0;
                    return new ReportsDto.CourseAttendanceReport(c.getCourseCode(), c.getCourseName(), list.size(), pct);
                })
                .toList();

        Map<Integer, List<Grade>> gradesByCourse = grades.stream()
                .collect(Collectors.groupingBy(g -> g.getExamination().getAcademicCourse().getId()));
        List<ReportsDto.CoursePerformanceReport> coursePerformanceReport = filteredCourses.stream()
                .map(c -> {
                    List<Grade> list = gradesByCourse.getOrDefault(c.getId(), List.of());
                    if (list.isEmpty()) {
                        return new ReportsDto.CoursePerformanceReport(c.getCourseCode(), c.getCourseName(), 0, 0.0, 0.0, 0.0);
                    }
                    double avg = Math.round(list.stream().mapToDouble(g -> g.getPercentage().doubleValue()).average().orElse(0) * 10.0) / 10.0;
                    double highest = list.stream().mapToDouble(g -> g.getMarksObtained().doubleValue()).max().orElse(0.0);
                    double coursePass = Math.round((list.stream().filter(Grade::isPassed).count() * 1000.0) / list.size()) / 10.0;
                    return new ReportsDto.CoursePerformanceReport(c.getCourseCode(), c.getCourseName(), list.size(), avg, highest, coursePass);
                })
                .toList();

        List<TimetableEntry> timetableEntries = timetableRepository.findAllWithDetails();
        List<ReportsDto.FacultyWorkloadReport> workload = facultyRepository.findAll().stream()
                .filter(f -> f.getEmploymentStatus() != FacultyStatus.ARCHIVED)
                .filter(f -> departmentId == null || f.getDepartment().getId().equals(departmentId))
                .map(f -> {
                    long coursesCount = courseRepository.findByFacultyId(f.getId()).size();
                    long minutes = timetableEntries.stream()
                            .filter(t -> t.getFaculty() != null && t.getFaculty().getId().equals(f.getId()))
                            .mapToLong(t -> Duration.between(t.getStartTime(), t.getEndTime()).toMinutes())
                            .sum();
                    return new ReportsDto.FacultyWorkloadReport(
                            f.getEmployeeCode(),
                            f.getFullName(),
                            f.getDepartment().getName(),
                            coursesCount,
                            Math.round(minutes / 60.0)
                    );
                })
                .toList();

        Map<FeeCategory, List<FeeRecord>> feesByCat = fees.stream()
                .collect(Collectors.groupingBy(FeeRecord::getFeeCategory, LinkedHashMap::new, Collectors.toList()));
        List<DashboardDto.FeeChartPoint> feeReport = feesByCat.entrySet().stream()
                .map(e -> {
                    BigDecimal col = e.getValue().stream().map(FeeRecord::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal pen = e.getValue().stream()
                            .map(f -> f.getTotalAmount().subtract(f.getPaidAmount()).max(BigDecimal.ZERO))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new DashboardDto.FeeChartPoint(e.getKey().name(), col, pen);
                })
                .toList();

        return new ReportsDto(
                totalStudents,
                totalEnrollments,
                averageAttendance,
                passPct,
                totalBilled,
                totalCollected,
                totalOutstanding,
                deptDistribution,
                courseEnrollmentReport,
                courseAttendanceReport,
                coursePerformanceReport,
                workload,
                feeReport
        );
    }

    @Transactional(readOnly = true)
    public String exportOverviewCsv(Integer departmentId, Integer semester, String academicYear) {
        ReportsDto report = generateReports(departmentId, semester, academicYear, null, null);
        StringBuilder sb = new StringBuilder();
        sb.append("Section,Item,Metric 1,Metric 2,Metric 3\n");
        for (var c : report.courseEnrollmentReport()) {
            sb.append("Course Enrollment,").append(CsvUtils.escapeCell(c.courseCode() + " - " + c.courseName())).append(',')
                    .append(CsvUtils.escapeCell(c.enrolled())).append(',')
                    .append(CsvUtils.escapeCell(c.capacity())).append(",\n");
        }
        for (var a : report.courseAttendanceReport()) {
            sb.append("Course Attendance,").append(CsvUtils.escapeCell(a.courseCode() + " - " + a.courseName())).append(',')
                    .append(CsvUtils.escapeCell(a.totalRecords())).append(',')
                    .append(CsvUtils.escapeCell(a.attendancePercentage() + "%")).append(",\n");
        }
        for (var p : report.coursePerformanceReport()) {
            sb.append("Course Performance,").append(CsvUtils.escapeCell(p.courseCode() + " - " + p.courseName())).append(',')
                    .append(CsvUtils.escapeCell(p.averagePercentage() + "%")).append(',')
                    .append(CsvUtils.escapeCell(p.highestMarks())).append(',')
                    .append(CsvUtils.escapeCell(p.passPercentage() + "%")).append('\n');
        }
        for (var w : report.facultyWorkloadReport()) {
            sb.append("Faculty Workload,").append(CsvUtils.escapeCell(w.facultyName())).append(',')
                    .append(CsvUtils.escapeCell(w.departmentName())).append(',')
                    .append(CsvUtils.escapeCell(w.coursesAssigned() + " courses")).append(',')
                    .append(CsvUtils.escapeCell(w.weeklyHours() + " hrs/week")).append('\n');
        }
        return sb.toString();
    }

    private boolean isAttended(AttendanceRecord r) {
        return r.getStatus() == AttendanceStatus.PRESENT
                || r.getStatus() == AttendanceStatus.LATE
                || r.getStatus() == AttendanceStatus.EXCUSED;
    }
}
