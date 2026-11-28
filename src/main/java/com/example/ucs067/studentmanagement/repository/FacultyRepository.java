package com.example.ucs067.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface FacultyRepository extends JpaRepository<Faculty, Integer>, JpaSpecificationExecutor<Faculty> {

    Optional<Faculty> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<Faculty> findByEmailIgnoreCase(String email);

    Optional<Faculty> findByUserId(Integer userId);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmailIgnoreCase(String email);

    long countByDepartmentId(Integer departmentId);

    long countByEmploymentStatus(FacultyStatus status);

    List<Faculty> findByDepartmentIdOrderByFullNameAsc(Integer departmentId);

    @Query("SELECT f FROM Faculty f LEFT JOIN FETCH f.department WHERE f.id = :id")
    Optional<Faculty> findByIdWithDepartment(Integer id);
}
