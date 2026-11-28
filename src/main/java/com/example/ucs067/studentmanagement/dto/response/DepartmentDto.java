package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.RecordStatus;

public record DepartmentDto(
        Integer id,
        String code,
        String name,
        String description,
        String headOfDepartment,
        RecordStatus status,
        long studentCount,
        long facultyCount,
        long courseCount,
        LocalDateTime createdAt
) {
}
