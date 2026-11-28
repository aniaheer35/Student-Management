package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.RecordStatus;

public record AcademicCourseDto(
        Integer id,
        String courseCode,
        String courseName,
        String description,
        Integer departmentId,
        String departmentName,
        String departmentCode,
        Integer facultyId,
        String facultyName,
        Integer credits,
        Integer semester,
        String academicYear,
        Integer maxCapacity,
        long enrolledCount,
        RecordStatus status,
        LocalDateTime createdAt
) {
}
