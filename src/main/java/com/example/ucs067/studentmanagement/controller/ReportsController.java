package com.example.ucs067.studentmanagement.controller;

import java.time.LocalDate;

import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.ReportsDto;
import com.example.ucs067.studentmanagement.service.ReportsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
@Tag(name = "Reports & Analytics", description = "Database-backed Institutional Reports")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping
    @Operation(summary = "Generate database-backed academic and operational analytics")
    public ResponseEntity<ApiResponse<ReportsDto>> getReports(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportsService.generateReports(departmentId, semester, academicYear, startDate, endDate)));
    }

    @GetMapping("/export")
    @Operation(summary = "Export overview analytics as CSV")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String academicYear) {
        String csv = reportsService.exportOverviewCsv(departmentId, semester, academicYear);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=campusflow-analytics-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
