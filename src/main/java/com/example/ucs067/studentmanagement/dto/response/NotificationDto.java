package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDateTime;

public record NotificationDto(
        Integer id,
        String title,
        String message,
        String type,
        String link,
        boolean read,
        LocalDateTime createdAt
) {
}
