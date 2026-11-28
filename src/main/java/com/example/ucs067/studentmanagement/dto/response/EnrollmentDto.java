package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;

public record EnrollmentDto(
        Integer id,
        Integer studentId,
        String studentName,
        String studentRollNumber,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        String departmentName,
        Integer credits,
        Integer semester,
        String academicYear,
        LocalDate enrollmentDate,
        CourseEnrollmentStatus status,
        LocalDateTime createdAt
) {
}
