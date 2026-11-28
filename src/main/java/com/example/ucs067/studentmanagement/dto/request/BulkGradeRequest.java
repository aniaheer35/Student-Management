package com.example.ucs067.studentmanagement.dto.request;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record BulkGradeRequest(
        @NotNull(message = "Examination ID is required") Integer examinationId,
        @NotEmpty(message = "Grade entries are required") @Valid List<Entry> entries
) {
    public record Entry(
            @NotNull(message = "Student ID is required") Integer studentId,
            @NotNull(message = "Marks obtained are required")
            @DecimalMin(value = "0.0", message = "Marks cannot be negative") BigDecimal marksObtained,
            String remarks
    ) {
    }
}
