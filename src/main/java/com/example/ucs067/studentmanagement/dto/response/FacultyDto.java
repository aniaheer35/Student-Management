package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.FacultyStatus;

public record FacultyDto(
        Integer id,
        String employeeCode,
        String fullName,
        String email,
        String phone,
        Integer departmentId,
        String departmentName,
        String departmentCode,
        String designation,
        String specialization,
        LocalDate joiningDate,
        FacultyStatus employmentStatus,
        long assignedCoursesCount,
        LocalDateTime createdAt
) {
}
