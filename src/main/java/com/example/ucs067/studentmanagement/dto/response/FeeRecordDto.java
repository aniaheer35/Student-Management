package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.example.ucs067.studentmanagement.enums.FeeCategory;
import com.example.ucs067.studentmanagement.enums.FeeStatus;

public record FeeRecordDto(
        Integer id,
        Integer studentId,
        String studentName,
        String studentRollNumber,
        String departmentName,
        FeeCategory feeCategory,
        String academicYear,
        Integer semester,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal outstandingBalance,
        LocalDate dueDate,
        FeeStatus status,
        String notes,
        LocalDateTime createdAt
) {
}
