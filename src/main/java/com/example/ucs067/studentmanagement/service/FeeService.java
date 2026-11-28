package com.example.ucs067.studentmanagement.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.CreateFeeRequest;
import com.example.ucs067.studentmanagement.dto.request.RecordPaymentRequest;
import com.example.ucs067.studentmanagement.dto.response.FeeRecordDto;
import com.example.ucs067.studentmanagement.dto.response.PaymentRecordDto;
import com.example.ucs067.studentmanagement.entity.FeeRecord;
import com.example.ucs067.studentmanagement.entity.PaymentRecord;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.FeeStatus;
import com.example.ucs067.studentmanagement.exception.BadRequestException;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.FeeRecordRepository;
import com.example.ucs067.studentmanagement.repository.PaymentRecordRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import com.example.ucs067.studentmanagement.util.CsvUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeeService {

    private final FeeRecordRepository feeRecordRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public FeeService(
            FeeRecordRepository feeRecordRepository,
            PaymentRecordRepository paymentRecordRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.feeRecordRepository = feeRecordRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<FeeRecordDto> listFees(Integer studentId, FeeStatus status) {
        List<FeeRecord> records;
        if (SecurityUtils.isStudent()) {
            Integer currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null) {
                return List.of();
            }
            records = feeRecordRepository.findByStudentIdWithDetails(currentStudentId);
        } else if (studentId != null) {
            records = feeRecordRepository.findByStudentIdWithDetails(studentId);
        } else {
            records = feeRecordRepository.findAllWithStudentDetails();
        }

        return records.stream()
                .map(this::toDtoWithCurrentStatus)
                .filter(dto -> status == null || dto.status() == status)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentRecordDto> getPaymentsForFee(Integer feeRecordId) {
        FeeRecord fee = feeRecordRepository.findByIdWithStudentDetails(feeRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee record not found"));

        if (SecurityUtils.isStudent() && !fee.getStudent().getId().equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Students can only view their own fee payments");
        }
        return paymentRecordRepository.findByFeeRecordIdWithDetails(feeRecordId).stream()
                .map(this::toPaymentDto)
                .toList();
    }

    @Transactional
    public FeeRecordDto createFee(CreateFeeRequest req) {
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        FeeRecord fee = new FeeRecord();
        fee.setStudent(student);
        fee.setFeeCategory(req.feeCategory());
        fee.setAcademicYear(req.academicYear().trim());
        fee.setSemester(req.semester());
        fee.setTotalAmount(req.totalAmount());
        fee.setPaidAmount(BigDecimal.ZERO);
        fee.setDueDate(req.dueDate());
        fee.setNotes(req.notes());
        fee.setStatus(computeStatus(req.totalAmount(), BigDecimal.ZERO, req.dueDate()));

        FeeRecord saved = feeRecordRepository.save(fee);

        if (student.getUser() != null) {
            notificationService.notifyUser(
                    student.getUser(),
                    "New Fee Assigned (" + req.feeCategory() + ")",
                    "Amount INR " + req.totalAmount() + " due by " + req.dueDate(),
                    "FEE",
                    "/fees"
            );
        }

        activityLogService.log("FEE_ASSIGNED", "FeeRecord", saved.getId(),
                "Assigned " + req.feeCategory() + " fee of " + req.totalAmount() + " to " + student.getName());
        return toDtoWithCurrentStatus(saved);
    }

    @Transactional
    public PaymentRecordDto recordPayment(Integer feeRecordId, RecordPaymentRequest req) {
        FeeRecord fee = feeRecordRepository.findByIdWithStudentDetails(feeRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee record not found"));

        String ref = req.paymentReference().trim().toUpperCase();
        if (paymentRecordRepository.existsByPaymentReference(ref)) {
            throw new ConflictException("Payment reference already exists: " + ref);
        }

        BigDecimal outstanding = fee.getTotalAmount().subtract(fee.getPaidAmount());
        if (req.amount().compareTo(outstanding) > 0) {
            throw new BadRequestException("Payment amount exceeds outstanding balance of " + outstanding);
        }

        Integer userId = SecurityUtils.getCurrentUserId();
        User recorder = userId != null ? userRepository.findById(userId).orElse(null) : null;

        PaymentRecord payment = new PaymentRecord();
        payment.setFeeRecord(fee);
        payment.setAmount(req.amount());
        payment.setPaymentReference(ref);
        payment.setPaymentMethod(req.paymentMethod().trim());
        payment.setPaymentDate(req.paymentDate() != null ? req.paymentDate() : LocalDate.now());
        payment.setRecordedBy(recorder);
        payment.setNotes(req.notes());
        PaymentRecord savedPayment = paymentRecordRepository.save(payment);

        BigDecimal newPaid = fee.getPaidAmount().add(req.amount());
        fee.setPaidAmount(newPaid);
        fee.setStatus(computeStatus(fee.getTotalAmount(), newPaid, fee.getDueDate()));
        feeRecordRepository.save(fee);

        activityLogService.log("PAYMENT_RECORDED", "PaymentRecord", savedPayment.getId(),
                "Recorded payment " + ref + " (" + req.amount() + ") for " + fee.getStudent().getName());
        return toPaymentDto(savedPayment);
    }

    @Transactional(readOnly = true)
    public String exportFeesCsv() {
        List<FeeRecordDto> fees = listFees(null, null);
        StringBuilder sb = new StringBuilder();
        sb.append("Fee ID,Roll Number,Student Name,Department,Category,Academic Year,Semester,Total Amount,Paid Amount,Outstanding,Due Date,Status\n");
        for (FeeRecordDto f : fees) {
            sb.append(CsvUtils.escapeCell(f.id())).append(',')
                    .append(CsvUtils.escapeCell(f.studentRollNumber())).append(',')
                    .append(CsvUtils.escapeCell(f.studentName())).append(',')
                    .append(CsvUtils.escapeCell(f.departmentName())).append(',')
                    .append(CsvUtils.escapeCell(f.feeCategory())).append(',')
                    .append(CsvUtils.escapeCell(f.academicYear())).append(',')
                    .append(CsvUtils.escapeCell(f.semester())).append(',')
                    .append(CsvUtils.escapeCell(f.totalAmount())).append(',')
                    .append(CsvUtils.escapeCell(f.paidAmount())).append(',')
                    .append(CsvUtils.escapeCell(f.outstandingBalance())).append(',')
                    .append(CsvUtils.escapeCell(f.dueDate())).append(',')
                    .append(CsvUtils.escapeCell(f.status()))
                    .append('\n');
        }
        return sb.toString();
    }

    public static FeeStatus computeStatus(BigDecimal totalAmount, BigDecimal paidAmount, LocalDate dueDate) {
        if (paidAmount.compareTo(totalAmount) >= 0) {
            return FeeStatus.PAID;
        }
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            return FeeStatus.OVERDUE;
        }
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            return FeeStatus.PARTIALLY_PAID;
        }
        return FeeStatus.UNPAID;
    }

    public FeeRecordDto toDtoWithCurrentStatus(FeeRecord f) {
        Student s = f.getStudent();
        BigDecimal outstanding = f.getTotalAmount().subtract(f.getPaidAmount()).max(BigDecimal.ZERO);
        FeeStatus derivedStatus = computeStatus(f.getTotalAmount(), f.getPaidAmount(), f.getDueDate());
        return new FeeRecordDto(
                f.getId(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                s.getDepartment() != null ? s.getDepartment().getName() : null,
                f.getFeeCategory(),
                f.getAcademicYear(),
                f.getSemester(),
                f.getTotalAmount(),
                f.getPaidAmount(),
                outstanding,
                f.getDueDate(),
                derivedStatus,
                f.getNotes(),
                f.getCreatedAt()
        );
    }

    public PaymentRecordDto toPaymentDto(PaymentRecord p) {
        FeeRecord fr = p.getFeeRecord();
        Student s = fr.getStudent();
        return new PaymentRecordDto(
                p.getId(),
                fr.getId(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                p.getAmount(),
                p.getPaymentReference(),
                p.getPaymentMethod(),
                p.getPaymentDate(),
                p.getRecordedBy() != null ? p.getRecordedBy().getUsername() : "system",
                p.getNotes(),
                p.getCreatedAt()
        );
    }
}
