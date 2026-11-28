package com.example.ucs067.studentmanagement.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExaminationRepository extends JpaRepository<Examination, Integer> {

    @Query("SELECT e FROM Examination e JOIN FETCH e.academicCourse ac LEFT JOIN FETCH ac.department LEFT JOIN FETCH ac.faculty ORDER BY e.examDate DESC")
    List<Examination> findAllWithCourseDetails();

    @Query("SELECT e FROM Examination e JOIN FETCH e.academicCourse ac LEFT JOIN FETCH ac.faculty WHERE e.id = :id")
    Optional<Examination> findByIdWithDetails(Integer id);

    @Query("SELECT e FROM Examination e JOIN FETCH e.academicCourse WHERE e.academicCourse.id = :courseId ORDER BY e.examDate DESC")
    List<Examination> findByAcademicCourseId(Integer courseId);

    @Query("SELECT e FROM Examination e JOIN FETCH e.academicCourse WHERE e.examDate >= :fromDate ORDER BY e.examDate ASC")
    List<Examination> findUpcoming(LocalDate fromDate);
}
