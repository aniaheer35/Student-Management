package com.example.ucs067.studentmanagement.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.MarkAttendanceRequest;
import com.example.ucs067.studentmanagement.dto.response.AttendanceRecordDto;
import com.example.ucs067.studentmanagement.dto.response.ClassSessionDto;
import com.example.ucs067.studentmanagement.dto.response.StudentAttendanceSummaryDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import com.example.ucs067.studentmanagement.entity.ClassSession;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.AttendanceRecordRepository;
import com.example.ucs067.studentmanagement.repository.ClassSessionRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import com.example.ucs067.studentmanagement.util.CsvUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages class sessions and attendance records.
 * Attendance percentage formula:
 * ((PRESENT + LATE + EXCUSED) / Total Recorded Sessions) * 100
 */
@Service
public class AttendanceService {

    private final ClassSessionRepository sessionRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final AcademicCourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ApplicationSettingService settingService;
    private final ActivityLogService activityLogService;

    public AttendanceService(
            ClassSessionRepository sessionRepository,
            AttendanceRecordRepository attendanceRepository,
            AcademicCourseRepository courseRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            ApplicationSettingService settingService,
            ActivityLogService activityLogService) {
        this.sessionRepository = sessionRepository;
        this.attendanceRepository = attendanceRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.settingService = settingService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public List<AttendanceRecordDto> markAttendance(MarkAttendanceRequest req) {
        AcademicCourse course = courseRepository.findByIdWithDetails(req.academicCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        verifyFacultyCourseAccess(course);

        ClassSession session = sessionRepository
                .findByAcademicCourseIdAndSessionDate(course.getId(), req.sessionDate())
                .orElseGet(() -> {
                    ClassSession s = new ClassSession();
                    s.setAcademicCourse(course);
                    s.setFaculty(course.getFaculty());
                    s.setSessionDate(req.sessionDate());
                    return s;
                });
        if (req.topic() != null) {
            session.setTopic(req.topic());
        }
        ClassSession savedSession = sessionRepository.save(session);

        Integer currentUserId = SecurityUtils.getCurrentUserId();
        User marker = currentUserId != null ? userRepository.findById(currentUserId).orElse(null) : null;

        List<AttendanceRecordDto> results = new ArrayList<>();
        for (MarkAttendanceRequest.Entry entry : req.entries()) {
            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + entry.studentId()));

            AttendanceRecord record = attendanceRepository
                    .findByClassSessionIdAndStudentId(savedSession.getId(), student.getId())
                    .orElseGet(() -> {
                        AttendanceRecord r = new AttendanceRecord();
                        r.setClassSession(savedSession);
                        r.setStudent(student);
                        return r;
                    });
            record.setStatus(entry.status());
            record.setRemarks(entry.remarks());
            record.setMarkedBy(marker);

            results.add(toDto(attendanceRepository.save(record)));
        }

        activityLogService.log("ATTENDANCE_MARKED", "ClassSession", savedSession.getId(),
                "Marked attendance for " + course.getCourseCode() + " on " + req.sessionDate()
                        + " (" + results.size() + " students)");
        return results;
    }

    @Transactional(readOnly = true)
    public List<ClassSessionDto> getSessionsForCourse(Integer courseId) {
        return sessionRepository.findByAcademicCourseIdOrderBySessionDateDesc(courseId).stream()
                .map(s -> {
                    List<AttendanceRecord> records = attendanceRepository.findBySessionIdWithDetails(s.getId());
                    long attended = records.stream()
                            .filter(r -> r.getStatus() == AttendanceStatus.PRESENT
                                    || r.getStatus() == AttendanceStatus.LATE
                                    || r.getStatus() == AttendanceStatus.EXCUSED)
                            .count();
                    return new ClassSessionDto(
                            s.getId(),
                            s.getAcademicCourse().getId(),
                            s.getAcademicCourse().getCourseCode(),
                            s.getAcademicCourse().getCourseName(),
                            s.getFaculty() != null ? s.getFaculty().getId() : null,
                            s.getFaculty() != null ? s.getFaculty().getFullName() : null,
                            s.getSessionDate(),
                            s.getTopic(),
                            attended,
                            records.size()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> getByCourseAndDate(Integer courseId, LocalDate date) {
        return sessionRepository.findByAcademicCourseIdAndSessionDate(courseId, date)
                .map(s -> attendanceRepository.findBySessionIdWithDetails(s.getId()).stream().map(this::toDto).toList())
                .orElse(List.of());
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> getByStudent(Integer studentId) {
        if (SecurityUtils.isStudent() && !studentId.equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Students can only view their own attendance");
        }
        return attendanceRepository.findByStudentIdWithDetails(studentId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentAttendanceSummaryDto> getCourseSummary(Integer courseId, LocalDate startDate, LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusMonths(6);
        LocalDate end = endDate != null ? endDate : LocalDate.now().plusDays(1);
        double threshold = settingService.getAttendanceThreshold();

        List<AttendanceRecord> records = attendanceRepository.findByCourseIdAndDateRange(courseId, start, end);
        Map<Integer, List<AttendanceRecord>> byStudent = new LinkedHashMap<>();
        for (AttendanceRecord r : records) {
            byStudent.computeIfAbsent(r.getStudent().getId(), k -> new ArrayList<>()).add(r);
        }

        return byStudent.values().stream()
                .map(list -> summarizeStudentRecords(list, threshold))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentAttendanceSummaryDto getStudentSummary(Integer studentId) {
        if (SecurityUtils.isStudent() && !studentId.equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Students can only view their own attendance summary");
        }
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        List<AttendanceRecord> records = attendanceRepository.findByStudentIdWithDetails(studentId);
        double threshold = settingService.getAttendanceThreshold();
        if (records.isEmpty()) {
            return new StudentAttendanceSummaryDto(
                    student.getId(), student.getName(), student.getRollNumber(),
                    0, 0, 0, 0, 0, 0.0, false);
        }
        return summarizeStudentRecords(records, threshold);
    }

    @Transactional(readOnly = true)
    public String exportCourseAttendanceCsv(Integer courseId, LocalDate startDate, LocalDate endDate) {
        List<StudentAttendanceSummaryDto> summaries = getCourseSummary(courseId, startDate, endDate);
        StringBuilder sb = new StringBuilder();
        sb.append("Student ID,Roll Number,Student Name,Total Sessions,Present,Late,Excused,Absent,Attendance %,Status\n");
        for (StudentAttendanceSummaryDto s : summaries) {
            sb.append(CsvUtils.escapeCell(s.studentId())).append(',')
                    .append(CsvUtils.escapeCell(s.rollNumber())).append(',')
                    .append(CsvUtils.escapeCell(s.studentName())).append(',')
                    .append(CsvUtils.escapeCell(s.totalSessions())).append(',')
                    .append(CsvUtils.escapeCell(s.presentCount())).append(',')
                    .append(CsvUtils.escapeCell(s.lateCount())).append(',')
                    .append(CsvUtils.escapeCell(s.excusedCount())).append(',')
                    .append(CsvUtils.escapeCell(s.absentCount())).append(',')
                    .append(CsvUtils.escapeCell(s.attendancePercentage())).append(',')
                    .append(CsvUtils.escapeCell(s.belowThreshold() ? "Low Attendance" : "Good Standing"))
                    .append('\n');
        }
        return sb.toString();
    }

    public StudentAttendanceSummaryDto summarizeStudentRecords(List<AttendanceRecord> records, double threshold) {
        Student student = records.get(0).getStudent();
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long excused = records.stream().filter(r -> r.getStatus() == AttendanceStatus.EXCUSED).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        long total = records.size();
        double pct = total == 0 ? 0.0 : Math.round(((present + late + excused) * 1000.0) / total) / 10.0;

        return new StudentAttendanceSummaryDto(
                student.getId(),
                student.getName(),
                student.getRollNumber(),
                total,
                present,
                late,
                excused,
                absent,
                pct,
                total > 0 && pct < threshold
        );
    }

    private void verifyFacultyCourseAccess(AcademicCourse course) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        if (SecurityUtils.isFaculty()) {
            Integer currentFacultyId = SecurityUtils.getCurrentFacultyId();
            if (currentFacultyId == null || course.getFaculty() == null
                    || !course.getFaculty().getId().equals(currentFacultyId)) {
                throw new ForbiddenException("Faculty members can only manage attendance for their assigned courses");
            }
            return;
        }
        throw new ForbiddenException("Only administrators or assigned faculty can record attendance");
    }

    public AttendanceRecordDto toDto(AttendanceRecord r) {
        ClassSession cs = r.getClassSession();
        AcademicCourse c = cs.getAcademicCourse();
        Student s = r.getStudent();
        return new AttendanceRecordDto(
                r.getId(),
                cs.getId(),
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                cs.getSessionDate(),
                cs.getTopic(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                r.getStatus(),
                r.getRemarks()
        );
    }
}
