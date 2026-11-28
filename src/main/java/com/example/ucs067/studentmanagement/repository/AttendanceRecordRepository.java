package com.example.ucs067.studentmanagement.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Integer> {

    Optional<AttendanceRecord> findByClassSessionIdAndStudentId(Integer classSessionId, Integer studentId);

    @Query("SELECT ar FROM AttendanceRecord ar JOIN FETCH ar.student JOIN FETCH ar.classSession cs JOIN FETCH cs.academicCourse WHERE cs.id = :sessionId ORDER BY ar.student.name ASC")
    List<AttendanceRecord> findBySessionIdWithDetails(Integer sessionId);

    @Query("SELECT ar FROM AttendanceRecord ar JOIN FETCH ar.classSession cs JOIN FETCH cs.academicCourse WHERE ar.student.id = :studentId ORDER BY cs.sessionDate DESC")
    List<AttendanceRecord> findByStudentIdWithDetails(Integer studentId);

    @Query("SELECT ar FROM AttendanceRecord ar JOIN FETCH ar.student JOIN FETCH ar.classSession cs JOIN FETCH cs.academicCourse WHERE cs.academicCourse.id = :courseId AND cs.sessionDate BETWEEN :startDate AND :endDate ORDER BY cs.sessionDate DESC, ar.student.name ASC")
    List<AttendanceRecord> findByCourseIdAndDateRange(Integer courseId, LocalDate startDate, LocalDate endDate);

    @Query("SELECT ar FROM AttendanceRecord ar JOIN FETCH ar.classSession cs JOIN FETCH cs.academicCourse WHERE cs.sessionDate BETWEEN :startDate AND :endDate")
    List<AttendanceRecord> findAllInDateRange(LocalDate startDate, LocalDate endDate);
}
