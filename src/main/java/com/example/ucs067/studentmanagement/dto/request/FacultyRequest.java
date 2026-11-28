package com.example.ucs067.studentmanagement.dto.request;

import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FacultyRequest(
        @NotBlank(message = "Employee code is required") String employeeCode,
        @NotBlank(message = "Full name is required") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Please provide a valid email address") String email,
        String phone,
        @NotNull(message = "Department is required") Integer departmentId,
        @NotBlank(message = "Designation is required") String designation,
        String specialization,
        LocalDate joiningDate,
        FacultyStatus employmentStatus
) {
}
