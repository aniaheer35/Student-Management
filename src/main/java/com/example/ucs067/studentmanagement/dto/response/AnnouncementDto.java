package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.AnnouncementAudience;
import com.example.ucs067.studentmanagement.enums.AnnouncementCategory;
import com.example.ucs067.studentmanagement.enums.AnnouncementPriority;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;

public record AnnouncementDto(
        Integer id,
        String title,
        String description,
        AnnouncementCategory category,
        AnnouncementPriority priority,
        AnnouncementAudience targetAudience,
        Integer departmentId,
        String departmentName,
        String createdByName,
        LocalDate publishDate,
        LocalDate expiryDate,
        AnnouncementStatus status,
        LocalDateTime createdAt
) {
}
