package com.example.ucs067.studentmanagement.controller;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.CreateFeeRequest;
import com.example.ucs067.studentmanagement.dto.request.RecordPaymentRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.FeeRecordDto;
import com.example.ucs067.studentmanagement.dto.response.PaymentRecordDto;
import com.example.ucs067.studentmanagement.enums.FeeStatus;
import com.example.ucs067.studentmanagement.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fees")
@Tag(name = "Fees & Payments", description = "Academic Fee Tracking & Payment Receipts")
public class FeeController {

    private final FeeService feeService;

    public FeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    @Operation(summary = "List fee records (students see only their own records)")
    public ResponseEntity<ApiResponse<List<FeeRecordDto>>> list(
            @RequestParam(required = false) Integer studentId,
            @RequestParam(required = false) FeeStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.listFees(studentId, status)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign a fee record to a student")
    public ResponseEntity<ApiResponse<FeeRecordDto>> create(@Valid @RequestBody CreateFeeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fee assigned successfully", feeService.createFee(req)));
    }

    @GetMapping("/{feeId}/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    @Operation(summary = "Get payment history for a fee record")
    public ResponseEntity<ApiResponse<List<PaymentRecordDto>>> getPayments(@PathVariable Integer feeId) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.getPaymentsForFee(feeId)));
    }

    @PostMapping("/{feeId}/payments")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Record a manual fee payment")
    public ResponseEntity<ApiResponse<PaymentRecordDto>> recordPayment(
            @PathVariable Integer feeId,
            @Valid @RequestBody RecordPaymentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment recorded successfully", feeService.recordPayment(feeId, req)));
    }

    @GetMapping("/export")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Export fee records report as CSV")
    public ResponseEntity<String> exportCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=campusflow-fees.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(feeService.exportFeesCsv());
    }
}
