package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.AcademicCourseRequest;
import com.example.ucs067.studentmanagement.dto.response.AcademicCourseDto;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.EnrollmentDto;
import com.example.ucs067.studentmanagement.dto.response.PageResponse;
import com.example.ucs067.studentmanagement.service.AcademicCourseService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@Tag(name = "Courses (v1)", description = "CampusFlow Academic Course Catalog")
public class AcademicCourseController {

    private final AcademicCourseService courseService;
    private final EnrollmentService enrollmentService;

    public AcademicCourseController(
            AcademicCourseService courseService,
            EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    @Operation(summary = "List courses with search and filters")
    public ResponseEntity<ApiResponse<PageResponse<AcademicCourseDto>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Integer facultyId,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = courseService.list(
                search, departmentId, semester, facultyId, includeArchived,
                PageRequest.of(page, size, Sort.by("courseCode").ascending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get course details")
    public ResponseEntity<ApiResponse<AcademicCourseDto>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.getById(id)));
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "List students currently enrolled in a course")
    public ResponseEntity<ApiResponse<List<EnrollmentDto>>> getEnrolledStudents(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getEnrolledStudentsForCourse(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create an academic course")
    public ResponseEntity<ApiResponse<AcademicCourseDto>> create(@Valid @RequestBody AcademicCourseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Course created successfully", courseService.create(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an academic course")
    public ResponseEntity<ApiResponse<AcademicCourseDto>> update(
            @PathVariable Integer id,
            @Valid @RequestBody AcademicCourseRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Course updated successfully", courseService.update(id, req)));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a course")
    public ResponseEntity<ApiResponse<AcademicCourseDto>> archive(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Course archived", courseService.archive(id)));
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restore an archived course")
    public ResponseEntity<ApiResponse<AcademicCourseDto>> restore(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Course restored", courseService.restore(id)));
    }
}
