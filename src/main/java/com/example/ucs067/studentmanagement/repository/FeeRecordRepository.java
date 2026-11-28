package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.FeeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface FeeRecordRepository extends JpaRepository<FeeRecord, Integer>, JpaSpecificationExecutor<FeeRecord> {

    @Query("SELECT f FROM FeeRecord f JOIN FETCH f.student s LEFT JOIN FETCH s.department ORDER BY f.dueDate DESC, f.id DESC")
    List<FeeRecord> findAllWithStudentDetails();

    @Query("SELECT f FROM FeeRecord f JOIN FETCH f.student s LEFT JOIN FETCH s.department WHERE f.id = :id")
    Optional<FeeRecord> findByIdWithStudentDetails(Integer id);

    @Query("SELECT f FROM FeeRecord f JOIN FETCH f.student WHERE f.student.id = :studentId ORDER BY f.dueDate DESC")
    List<FeeRecord> findByStudentIdWithDetails(Integer studentId);

    boolean existsByStudentId(Integer studentId);
}
