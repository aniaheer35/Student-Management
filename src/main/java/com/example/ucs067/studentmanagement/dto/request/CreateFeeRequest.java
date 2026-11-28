package com.example.ucs067.studentmanagement.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.FeeCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateFeeRequest(
        @NotNull(message = "Student is required") Integer studentId,
        @NotNull(message = "Fee category is required") FeeCategory feeCategory,
        @NotBlank(message = "Academic year is required") String academicYear,
        @NotNull(message = "Semester is required") @Min(1) @Max(12) Integer semester,
        @NotNull(message = "Total amount is required")
        @DecimalMin(value = "0.01", message = "Total amount must be greater than zero") BigDecimal totalAmount,
        @NotNull(message = "Due date is required") LocalDate dueDate,
        String notes
) {
}
