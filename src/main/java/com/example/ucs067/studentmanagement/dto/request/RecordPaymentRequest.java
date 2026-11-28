package com.example.ucs067.studentmanagement.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RecordPaymentRequest(
        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero") BigDecimal amount,
        @NotBlank(message = "Payment reference is required") String paymentReference,
        @NotBlank(message = "Payment method is required") String paymentMethod,
        LocalDate paymentDate,
        String notes
) {
}
