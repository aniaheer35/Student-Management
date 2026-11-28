package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDateTime;
import java.util.Set;

public record UserProfileDto(
        Integer id,
        String username,
        String email,
        String fullName,
        boolean active,
        Set<String> roles,
        Integer studentId,
        Integer facultyId,
        LocalDateTime createdAt
) {
}
