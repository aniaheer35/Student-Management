package com.example.ucs067.studentmanagement.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EnrollmentRequest(
        @NotNull(message = "Student is required") Integer studentId,
        @NotNull(message = "Course is required") Integer academicCourseId,
        @NotNull(message = "Semester is required") @Min(1) @Max(12) Integer semester,
        @NotBlank(message = "Academic year is required") String academicYear
) {
}
