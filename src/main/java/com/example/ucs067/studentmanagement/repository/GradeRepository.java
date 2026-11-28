package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GradeRepository extends JpaRepository<Grade, Integer> {

    Optional<Grade> findByExaminationIdAndStudentId(Integer examinationId, Integer studentId);

    @Query("SELECT g FROM Grade g JOIN FETCH g.student JOIN FETCH g.examination e JOIN FETCH e.academicCourse WHERE e.id = :examId ORDER BY g.student.name ASC")
    List<Grade> findByExaminationIdWithDetails(Integer examId);

    @Query("SELECT g FROM Grade g JOIN FETCH g.examination e JOIN FETCH e.academicCourse WHERE g.student.id = :studentId ORDER BY e.examDate DESC")
    List<Grade> findByStudentIdWithDetails(Integer studentId);

    @Query("SELECT g FROM Grade g JOIN FETCH g.examination e JOIN FETCH e.academicCourse WHERE g.student.id = :studentId AND e.resultsPublished = true ORDER BY e.examDate DESC")
    List<Grade> findPublishedByStudentIdWithDetails(Integer studentId);

    @Query("SELECT g FROM Grade g JOIN FETCH g.examination e JOIN FETCH e.academicCourse")
    List<Grade> findAllWithDetails();
}
