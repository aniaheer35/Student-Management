package com.example.ucs067.studentmanagement.dto.request;

import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.AnnouncementAudience;
import com.example.ucs067.studentmanagement.enums.AnnouncementCategory;
import com.example.ucs067.studentmanagement.enums.AnnouncementPriority;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AnnouncementRequest(
        @NotBlank(message = "Title is required") String title,
        @NotBlank(message = "Description is required") String description,
        @NotNull(message = "Category is required") AnnouncementCategory category,
        AnnouncementPriority priority,
        AnnouncementAudience targetAudience,
        Integer departmentId,
        LocalDate publishDate,
        LocalDate expiryDate,
        AnnouncementStatus status
) {
}
