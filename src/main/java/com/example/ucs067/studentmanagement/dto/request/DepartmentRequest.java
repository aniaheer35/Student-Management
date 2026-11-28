package com.example.ucs067.studentmanagement.dto.request;

import com.example.ucs067.studentmanagement.enums.RecordStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @NotBlank(message = "Department code is required")
        @Size(max = 20, message = "Department code cannot exceed 20 characters") String code,
        @NotBlank(message = "Department name is required")
        @Size(max = 150, message = "Department name cannot exceed 150 characters") String name,
        @Size(max = 500) String description,
        @Size(max = 150) String headOfDepartment,
        RecordStatus status
) {
}
