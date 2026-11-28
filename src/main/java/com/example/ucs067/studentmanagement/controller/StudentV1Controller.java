package com.example.ucs067.studentmanagement.controller;

import com.example.ucs067.studentmanagement.dto.request.StudentRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.PageResponse;
import com.example.ucs067.studentmanagement.dto.response.StudentDto;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/students")
@Tag(name = "Students (v1)", description = "Advanced Student Management API")
public class StudentV1Controller {

    private final StudentService studentService;

    public StudentV1Controller(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Search, filter, paginate and sort students")
    public ResponseEntity<ApiResponse<PageResponse<StudentDto>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) String academicYear,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = Sort.by("asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC, sortBy);
        var result = studentService.search(
                search, departmentId, semester, status, academicYear, includeArchived, PageRequest.of(page, size, sort));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student profile by ID (students may only access their own record)")
    public ResponseEntity<ApiResponse<StudentDto>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok(studentService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new student")
    public ResponseEntity<ApiResponse<StudentDto>> create(@Valid @RequestBody StudentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Student created successfully", studentService.create(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an existing student")
    public ResponseEntity<ApiResponse<StudentDto>> update(
            @PathVariable Integer id,
            @Valid @RequestBody StudentRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Student updated successfully", studentService.update(id, req)));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a student")
    public ResponseEntity<ApiResponse<StudentDto>> archive(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Student archived", studentService.archive(id)));
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restore an archived student")
    public ResponseEntity<ApiResponse<StudentDto>> restore(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Student restored", studentService.restore(id)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a student (blocked if dependent enrollments or fees exist)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id) {
        studentService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Student deleted successfully", null));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Export filtered student directory as CSV")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) EnrollmentStatus status) {
        String csv = studentService.exportCsv(search, departmentId, semester, status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=campusflow-students.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
