package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;

public record StudentDto(
        Integer id,
        String rollNumber,
        String name,
        String email,
        String phone,
        LocalDate dateOfBirth,
        String gender,
        Integer departmentId,
        String departmentName,
        String departmentCode,
        String program,
        Integer semester,
        String academicYear,
        LocalDate admissionDate,
        String address,
        String guardianName,
        String guardianContact,
        EnrollmentStatus enrollmentStatus,
        Double attendancePercentage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
