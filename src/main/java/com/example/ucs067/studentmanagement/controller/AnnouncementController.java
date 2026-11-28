package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.AnnouncementRequest;
import com.example.ucs067.studentmanagement.dto.response.AnnouncementDto;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import com.example.ucs067.studentmanagement.service.AnnouncementService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/announcements")
@Tag(name = "Announcements", description = "Campus Announcements & Notices")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    @Operation(summary = "List announcements filtered by role audience and search")
    public ResponseEntity<ApiResponse<List<AnnouncementDto>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AnnouncementStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(announcementService.list(search, status)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Create an announcement")
    public ResponseEntity<ApiResponse<AnnouncementDto>> create(@Valid @RequestBody AnnouncementRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Announcement created", announcementService.create(req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Update an announcement")
    public ResponseEntity<ApiResponse<AnnouncementDto>> update(
            @PathVariable Integer id,
            @Valid @RequestBody AnnouncementRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement updated", announcementService.update(id, req)));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Publish an announcement")
    public ResponseEntity<ApiResponse<AnnouncementDto>> publish(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement published", announcementService.publish(id)));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Archive an announcement")
    public ResponseEntity<ApiResponse<AnnouncementDto>> archive(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement archived", announcementService.archive(id)));
    }
}
