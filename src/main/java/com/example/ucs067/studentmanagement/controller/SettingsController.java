package com.example.ucs067.studentmanagement.controller;

import java.util.Map;

import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.GlobalSearchDto;
import com.example.ucs067.studentmanagement.service.ApplicationSettingService;
import com.example.ucs067.studentmanagement.service.GlobalSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Settings & Search", description = "Application Configuration & Global Command Search")
public class SettingsController {

    private final ApplicationSettingService settingService;
    private final GlobalSearchService globalSearchService;

    public SettingsController(
            ApplicationSettingService settingService,
            GlobalSearchService globalSearchService) {
        this.settingService = settingService;
        this.globalSearchService = globalSearchService;
    }

    @GetMapping("/settings")
    @Operation(summary = "Get current institution and academic configuration settings")
    public ResponseEntity<ApiResponse<Map<String, String>>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(settingService.getAsMap()));
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update institution, attendance threshold, and grading settings")
    public ResponseEntity<ApiResponse<Map<String, String>>> updateSettings(@RequestBody Map<String, String> updates) {
        return ResponseEntity.ok(ApiResponse.ok("Settings updated successfully", settingService.updateSettings(updates)));
    }

    @GetMapping("/search")
    @Operation(summary = "Global search across authorized students, faculty, departments, courses, and announcements")
    public ResponseEntity<ApiResponse<GlobalSearchDto>> globalSearch(@RequestParam(defaultValue = "") String q) {
        return ResponseEntity.ok(ApiResponse.ok(globalSearchService.search(q)));
    }
}
