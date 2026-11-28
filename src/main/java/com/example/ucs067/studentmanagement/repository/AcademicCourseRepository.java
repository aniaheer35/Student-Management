package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface AcademicCourseRepository
        extends JpaRepository<AcademicCourse, Integer>, JpaSpecificationExecutor<AcademicCourse> {

    Optional<AcademicCourse> findByCourseCodeIgnoreCase(String courseCode);

    boolean existsByCourseCodeIgnoreCase(String courseCode);

    long countByDepartmentId(Integer departmentId);

    long countByStatus(RecordStatus status);

    List<AcademicCourse> findByFacultyId(Integer facultyId);

    List<AcademicCourse> findByDepartmentId(Integer departmentId);

    @Query("SELECT c FROM AcademicCourse c LEFT JOIN FETCH c.department LEFT JOIN FETCH c.faculty WHERE c.id = :id")
    Optional<AcademicCourse> findByIdWithDetails(Integer id);
}
