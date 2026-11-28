package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;

public record ClassSessionDto(
        Integer id,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        Integer facultyId,
        String facultyName,
        LocalDate sessionDate,
        String topic,
        long presentCount,
        long totalMarked
) {
}
