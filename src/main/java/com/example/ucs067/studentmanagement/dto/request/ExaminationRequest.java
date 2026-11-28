package com.example.ucs067.studentmanagement.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.ExamType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ExaminationRequest(
        @NotBlank(message = "Examination name is required") String name,
        @NotNull(message = "Examination type is required") ExamType examType,
        @NotNull(message = "Course is required") Integer academicCourseId,
        @NotNull(message = "Semester is required") @Min(1) @Max(12) Integer semester,
        @NotBlank(message = "Academic year is required") String academicYear,
        @NotNull(message = "Examination date is required") LocalDate examDate,
        @NotNull(message = "Maximum marks are required")
        @DecimalMin(value = "1.0", message = "Maximum marks must be positive") BigDecimal maxMarks,
        @NotNull(message = "Passing marks are required")
        @DecimalMin(value = "0.0", message = "Passing marks cannot be negative") BigDecimal passingMarks,
        BigDecimal weightage
) {
}
