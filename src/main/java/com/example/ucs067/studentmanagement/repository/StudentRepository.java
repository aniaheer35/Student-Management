package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface StudentRepository
        extends JpaRepository<Student, Integer>, JpaSpecificationExecutor<Student> {

    List<Student> findByName(String name);

    List<Student> findByNameContaining(String keyword);

    List<Student> findByEmail(String email);

    Optional<Student> findByRollNumber(String rollNumber);

    Optional<Student> findByEmailIgnoreCase(String email);

    Optional<Student> findByUserId(Integer userId);

    boolean existsByRollNumber(String rollNumber);

    boolean existsByEmailIgnoreCase(String email);

    long countByDepartmentId(Integer departmentId);

    long countByEnrollmentStatus(EnrollmentStatus status);

    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.department WHERE s.id = :id")
    Optional<Student> findByIdWithDepartment(Integer id);

    @Query("SELECT s.department.name, COUNT(s) FROM Student s WHERE s.department IS NOT NULL AND s.enrollmentStatus <> 'ARCHIVED' GROUP BY s.department.name")
    List<Object[]> countActiveByDepartment();
}
