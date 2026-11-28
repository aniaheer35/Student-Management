package com.example.ucs067.studentmanagement.controller;

import java.time.LocalDate;
import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.MarkAttendanceRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.AttendanceRecordDto;
import com.example.ucs067.studentmanagement.dto.response.ClassSessionDto;
import com.example.ucs067.studentmanagement.dto.response.StudentAttendanceSummaryDto;
import com.example.ucs067.studentmanagement.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/attendance")
@Tag(name = "Attendance", description = "Session Attendance Tracking & Reports")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/mark")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Mark or update attendance for a course session")
    public ResponseEntity<ApiResponse<List<AttendanceRecordDto>>> mark(@Valid @RequestBody MarkAttendanceRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance saved successfully", attendanceService.markAttendance(req)));
    }

    @GetMapping("/courses/{courseId}/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List recorded class sessions for a course")
    public ResponseEntity<ApiResponse<List<ClassSessionDto>>> getSessions(@PathVariable Integer courseId) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getSessionsForCourse(courseId)));
    }

    @GetMapping("/courses/{courseId}/session")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get attendance records for a specific course and date")
    public ResponseEntity<ApiResponse<List<AttendanceRecordDto>>> getByCourseAndDate(
            @PathVariable Integer courseId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getByCourseAndDate(courseId, date)));
    }

    @GetMapping("/courses/{courseId}/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get student-wise attendance percentage summary for a course")
    public ResponseEntity<ApiResponse<List<StudentAttendanceSummaryDto>>> getCourseSummary(
            @PathVariable Integer courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getCourseSummary(courseId, startDate, endDate)));
    }

    @GetMapping("/courses/{courseId}/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Export course attendance report as CSV")
    public ResponseEntity<String> exportCsv(
            @PathVariable Integer courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String csv = attendanceService.exportCourseAttendanceCsv(courseId, startDate, endDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=attendance-course-" + courseId + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/students/{studentId}")
    @Operation(summary = "Get attendance records for a student")
    public ResponseEntity<ApiResponse<List<AttendanceRecordDto>>> getByStudent(@PathVariable Integer studentId) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getByStudent(studentId)));
    }

    @GetMapping("/students/{studentId}/summary")
    @Operation(summary = "Get overall attendance summary for a student")
    public ResponseEntity<ApiResponse<StudentAttendanceSummaryDto>> getStudentSummary(@PathVariable Integer studentId) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getStudentSummary(studentId)));
    }
}
