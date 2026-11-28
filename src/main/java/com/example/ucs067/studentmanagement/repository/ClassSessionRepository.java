package com.example.ucs067.studentmanagement.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.ClassSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Integer> {

    Optional<ClassSession> findByAcademicCourseIdAndSessionDate(Integer academicCourseId, LocalDate sessionDate);

    List<ClassSession> findByAcademicCourseIdOrderBySessionDateDesc(Integer academicCourseId);

    @Query("SELECT cs FROM ClassSession cs JOIN FETCH cs.academicCourse LEFT JOIN FETCH cs.faculty WHERE cs.id = :id")
    Optional<ClassSession> findByIdWithDetails(Integer id);
}
