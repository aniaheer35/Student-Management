package com.example.ucs067.studentmanagement.service;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.DepartmentRequest;
import com.example.ucs067.studentmanagement.dto.response.DepartmentDto;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AcademicCourseRepository courseRepository;
    private final ActivityLogService activityLogService;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            AcademicCourseRepository courseRepository,
            ActivityLogService activityLogService) {
        this.departmentRepository = departmentRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.courseRepository = courseRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> list(String search, boolean includeArchived) {
        List<Department> departments = StringUtils.hasText(search)
                ? departmentRepository.findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(search.trim(), search.trim())
                : departmentRepository.findAll();
        return departments.stream()
                .filter(d -> includeArchived || d.getStatus() != RecordStatus.ARCHIVED)
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDto getById(Integer id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        return toDto(dept);
    }

    @Transactional
    public DepartmentDto create(DepartmentRequest req) {
        String code = req.code().trim().toUpperCase();
        String name = req.name().trim();
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name already exists: " + name);
        }

        Department dept = new Department();
        dept.setCode(code);
        dept.setName(name);
        dept.setDescription(req.description());
        dept.setHeadOfDepartment(req.headOfDepartment());
        dept.setStatus(req.status() != null ? req.status() : RecordStatus.ACTIVE);

        Department saved = departmentRepository.save(dept);
        activityLogService.log("DEPARTMENT_CREATED", "Department", saved.getId(),
                "Created department " + saved.getCode() + " - " + saved.getName());
        return toDto(saved);
    }

    @Transactional
    public DepartmentDto update(Integer id, DepartmentRequest req) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        String code = req.code().trim().toUpperCase();
        departmentRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Department code already exists: " + code);
            }
        });

        dept.setCode(code);
        dept.setName(req.name().trim());
        dept.setDescription(req.description());
        dept.setHeadOfDepartment(req.headOfDepartment());
        if (req.status() != null) {
            dept.setStatus(req.status());
        }

        Department saved = departmentRepository.save(dept);
        activityLogService.log("DEPARTMENT_UPDATED", "Department", saved.getId(),
                "Updated department " + saved.getCode());
        return toDto(saved);
    }

    @Transactional
    public DepartmentDto archive(Integer id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        dept.setStatus(RecordStatus.ARCHIVED);
        Department saved = departmentRepository.save(dept);
        activityLogService.log("DEPARTMENT_ARCHIVED", "Department", id,
                "Archived department " + saved.getCode());
        return toDto(saved);
    }

    @Transactional
    public void delete(Integer id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        long students = studentRepository.countByDepartmentId(id);
        long faculty = facultyRepository.countByDepartmentId(id);
        long courses = courseRepository.countByDepartmentId(id);
        if (students > 0 || faculty > 0 || courses > 0) {
            throw new ConflictException(
                    "Cannot delete department with dependent records (students=" + students
                            + ", faculty=" + faculty + ", courses=" + courses + "). Archive it instead.");
        }
        departmentRepository.delete(dept);
        activityLogService.log("DEPARTMENT_DELETED", "Department", id,
                "Deleted department " + dept.getCode());
    }

    public DepartmentDto toDto(Department dept) {
        return new DepartmentDto(
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                dept.getDescription(),
                dept.getHeadOfDepartment(),
                dept.getStatus(),
                studentRepository.countByDepartmentId(dept.getId()),
                facultyRepository.countByDepartmentId(dept.getId()),
                courseRepository.countByDepartmentId(dept.getId()),
                dept.getCreatedAt()
        );
    }
}
