package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.BulkGradeRequest;
import com.example.ucs067.studentmanagement.dto.request.ExaminationRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.ExaminationDto;
import com.example.ucs067.studentmanagement.dto.response.GradeDto;
import com.example.ucs067.studentmanagement.service.ExaminationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1")
@Tag(name = "Examinations & Grades", description = "Examination Management, Bulk Marks & Results")
public class ExaminationController {

    private final ExaminationService examinationService;

    public ExaminationController(ExaminationService examinationService) {
        this.examinationService = examinationService;
    }

    @GetMapping("/examinations")
    @Operation(summary = "List examinations")
    public ResponseEntity<ApiResponse<List<ExaminationDto>>> listExaminations(
            @RequestParam(required = false) Integer courseId) {
        return ResponseEntity.ok(ApiResponse.ok(examinationService.listExaminations(courseId)));
    }

    @PostMapping("/examinations")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Create a new examination")
    public ResponseEntity<ApiResponse<ExaminationDto>> createExamination(
            @Valid @RequestBody ExaminationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Examination created successfully", examinationService.createExamination(req)));
    }

    @PatchMapping("/examinations/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Publish examination results and notify enrolled students")
    public ResponseEntity<ApiResponse<ExaminationDto>> publishResults(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Results published", examinationService.publishResults(id)));
    }

    @GetMapping("/examinations/{id}/grades")
    @Operation(summary = "Get grades for an examination")
    public ResponseEntity<ApiResponse<List<GradeDto>>> getGradesForExam(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok(examinationService.getGradesForExam(id)));
    }

    @PostMapping("/grades/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Save or update student marks in bulk")
    public ResponseEntity<ApiResponse<List<GradeDto>>> saveGrades(@Valid @RequestBody BulkGradeRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Grades saved successfully", examinationService.saveGrades(req)));
    }

    @GetMapping("/grades/student/{studentId}")
    @Operation(summary = "Get grades for a student (students see published results only)")
    public ResponseEntity<ApiResponse<List<GradeDto>>> getGradesForStudent(@PathVariable Integer studentId) {
        return ResponseEntity.ok(ApiResponse.ok(examinationService.getGradesForStudent(studentId)));
    }
}
