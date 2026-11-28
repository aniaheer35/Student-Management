package com.example.ucs067.studentmanagement.dto.request;

import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record StudentRequest(
        @NotBlank(message = "Student name is required") String name,
        @NotBlank(message = "Student email is required") @Email(message = "Please provide a valid email address") String email,
        String rollNumber,
        String phone,
        LocalDate dateOfBirth,
        String gender,
        Integer departmentId,
        String program,
        @Min(value = 1, message = "Semester must be between 1 and 12")
        @Max(value = 12, message = "Semester must be between 1 and 12") Integer semester,
        String academicYear,
        LocalDate admissionDate,
        String address,
        String guardianName,
        String guardianContact,
        EnrollmentStatus enrollmentStatus
) {
}
