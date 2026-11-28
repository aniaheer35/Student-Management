package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.TimetableEntryRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.TimetableEntryDto;
import com.example.ucs067.studentmanagement.service.TimetableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/timetable")
@Tag(name = "Timetable", description = "Academic Weekly Schedule & Conflict Detection")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping
    @Operation(summary = "Get weekly timetable (filtered by department, semester, faculty, or student enrollments)")
    public ResponseEntity<ApiResponse<List<TimetableEntryDto>>> list(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Integer facultyId) {
        return ResponseEntity.ok(ApiResponse.ok(timetableService.list(departmentId, semester, facultyId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create timetable entry with classroom, faculty, and student-group conflict checks")
    public ResponseEntity<ApiResponse<TimetableEntryDto>> create(@Valid @RequestBody TimetableEntryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Timetable entry created", timetableService.create(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update timetable entry")
    public ResponseEntity<ApiResponse<TimetableEntryDto>> update(
            @PathVariable Integer id,
            @Valid @RequestBody TimetableEntryRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Timetable entry updated", timetableService.update(id, req)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete timetable entry")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Integer id) {
        timetableService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Timetable entry deleted", null));
    }
}
