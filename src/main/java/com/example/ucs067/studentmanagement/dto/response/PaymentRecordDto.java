package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentRecordDto(
        Integer id,
        Integer feeRecordId,
        Integer studentId,
        String studentName,
        String studentRollNumber,
        BigDecimal amount,
        String paymentReference,
        String paymentMethod,
        LocalDate paymentDate,
        String recordedByUsername,
        String notes,
        LocalDateTime createdAt
) {
}
