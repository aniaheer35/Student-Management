package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.EnrollmentRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.EnrollmentDto;
import com.example.ucs067.studentmanagement.dto.response.PageResponse;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/enrollments")
@Tag(name = "Enrollments", description = "Course Enrollment Management")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    @Operation(summary = "List enrollments (automatically scoped for students)")
    public ResponseEntity<ApiResponse<PageResponse<EnrollmentDto>>> list(
            @RequestParam(required = false) Integer studentId,
            @RequestParam(required = false) Integer courseId,
            @RequestParam(required = false) CourseEnrollmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = enrollmentService.list(
                studentId, courseId, status, PageRequest.of(page, size, Sort.by("id").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Get enrollments for a specific student")
    public ResponseEntity<ApiResponse<List<EnrollmentDto>>> getByStudent(@PathVariable Integer studentId) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getByStudent(studentId)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    @Operation(summary = "Enroll a student into an academic course")
    public ResponseEntity<ApiResponse<EnrollmentDto>> enroll(@Valid @RequestBody EnrollmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Student enrolled successfully", enrollmentService.enroll(req)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    @Operation(summary = "Cancel an enrollment")
    public ResponseEntity<ApiResponse<EnrollmentDto>> cancel(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Enrollment cancelled", enrollmentService.cancel(id)));
    }
}
