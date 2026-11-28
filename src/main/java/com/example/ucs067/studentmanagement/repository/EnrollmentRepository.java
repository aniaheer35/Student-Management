package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentRepository
        extends JpaRepository<Enrollment, Integer>, JpaSpecificationExecutor<Enrollment> {

    boolean existsByStudentIdAndAcademicCourseIdAndSemesterAndAcademicYearAndStatusNot(
            Integer studentId,
            Integer academicCourseId,
            Integer semester,
            String academicYear,
            CourseEnrollmentStatus excludedStatus);

    Optional<Enrollment> findByStudentIdAndAcademicCourseIdAndSemesterAndAcademicYear(
            Integer studentId,
            Integer academicCourseId,
            Integer semester,
            String academicYear);

    long countByAcademicCourseIdAndStatus(Integer academicCourseId, CourseEnrollmentStatus status);

    boolean existsByStudentId(Integer studentId);

    boolean existsByAcademicCourseId(Integer academicCourseId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.student JOIN FETCH e.academicCourse ac LEFT JOIN FETCH ac.department WHERE e.student.id = :studentId ORDER BY e.enrollmentDate DESC")
    List<Enrollment> findByStudentIdWithDetails(Integer studentId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.student s LEFT JOIN FETCH s.department WHERE e.academicCourse.id = :courseId AND e.status = :status ORDER BY s.name ASC")
    List<Enrollment> findByCourseIdAndStatusWithStudents(Integer courseId, CourseEnrollmentStatus status);

    @Query("SELECT e.academicCourse.id, COUNT(e) FROM Enrollment e WHERE e.status = 'ENROLLED' GROUP BY e.academicCourse.id")
    List<Object[]> countActiveEnrollmentsByCourse();
}
