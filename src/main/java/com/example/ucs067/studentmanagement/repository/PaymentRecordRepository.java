package com.example.ucs067.studentmanagement.repository;

import java.util.List;

import com.example.ucs067.studentmanagement.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Integer> {

    boolean existsByPaymentReference(String paymentReference);

    @Query("SELECT p FROM PaymentRecord p JOIN FETCH p.feeRecord fr JOIN FETCH fr.student LEFT JOIN FETCH p.recordedBy WHERE fr.id = :feeRecordId ORDER BY p.paymentDate DESC, p.id DESC")
    List<PaymentRecord> findByFeeRecordIdWithDetails(Integer feeRecordId);

    @Query("SELECT p FROM PaymentRecord p JOIN FETCH p.feeRecord fr JOIN FETCH fr.student ORDER BY p.paymentDate DESC, p.id DESC")
    List<PaymentRecord> findAllWithDetails();
}
