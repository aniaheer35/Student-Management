package com.example.ucs067.studentmanagement.controller;

import com.example.ucs067.studentmanagement.dto.request.FacultyRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.FacultyDto;
import com.example.ucs067.studentmanagement.dto.response.PageResponse;
import com.example.ucs067.studentmanagement.service.FacultyService;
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
@RequestMapping("/api/v1/faculty")
@Tag(name = "Faculty", description = "Faculty Management")
public class FacultyController {

    private final FacultyService facultyService;

    public FacultyController(FacultyService facultyService) {
        this.facultyService = facultyService;
    }

    @GetMapping
    @Operation(summary = "List faculty members with search and department filter")
    public ResponseEntity<ApiResponse<PageResponse<FacultyDto>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = facultyService.list(
                search, departmentId, includeArchived, PageRequest.of(page, size, Sort.by("fullName").ascending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get faculty profile")
    public ResponseEntity<ApiResponse<FacultyDto>> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok(facultyService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a faculty member")
    public ResponseEntity<ApiResponse<FacultyDto>> create(@Valid @RequestBody FacultyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Faculty member added successfully", facultyService.create(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a faculty member")
    public ResponseEntity<ApiResponse<FacultyDto>> update(
            @PathVariable Integer id,
            @Valid @RequestBody FacultyRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Faculty member updated successfully", facultyService.update(id, req)));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a faculty member")
    public ResponseEntity<ApiResponse<FacultyDto>> archive(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Faculty archived", facultyService.archive(id)));
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restore an archived faculty member")
    public ResponseEntity<ApiResponse<FacultyDto>> restore(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Faculty restored", facultyService.restore(id)));
    }
}
