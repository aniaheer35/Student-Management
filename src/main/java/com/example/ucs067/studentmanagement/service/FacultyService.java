package com.example.ucs067.studentmanagement.service;

import com.example.ucs067.studentmanagement.dto.request.FacultyRequest;
import com.example.ucs067.studentmanagement.dto.response.FacultyDto;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicCourseRepository courseRepository;
    private final ActivityLogService activityLogService;

    public FacultyService(
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            AcademicCourseRepository courseRepository,
            ActivityLogService activityLogService) {
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public Page<FacultyDto> list(String search, Integer departmentId, boolean includeArchived, Pageable pageable) {
        Specification<Faculty> spec = Specification.where((root, q, cb) -> cb.conjunction());
        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("fullName")), like),
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(cb.lower(root.get("employeeCode")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("specialization"), "")), like)
            ));
        }
        if (departmentId != null) {
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("department", JoinType.LEFT).get("id"), departmentId));
        }
        if (!includeArchived) {
            spec = spec.and((root, q, cb) -> cb.notEqual(root.get("employmentStatus"), FacultyStatus.ARCHIVED));
        }
        return facultyRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public FacultyDto getById(Integer id) {
        Faculty faculty = facultyRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));
        return toDto(faculty);
    }

    @Transactional
    public FacultyDto create(FacultyRequest req) {
        String empCode = req.employeeCode().trim().toUpperCase();
        String email = req.email().trim().toLowerCase();
        if (facultyRepository.existsByEmployeeCodeIgnoreCase(empCode)) {
            throw new ConflictException("Employee code already exists: " + empCode);
        }
        if (facultyRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Faculty email already exists: " + email);
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Faculty faculty = new Faculty();
        applyRequest(faculty, req, dept);
        Faculty saved = facultyRepository.save(faculty);
        activityLogService.log("FACULTY_CREATED", "Faculty", saved.getId(),
                "Added faculty " + saved.getEmployeeCode() + " - " + saved.getFullName());
        return toDto(saved);
    }

    @Transactional
    public FacultyDto update(Integer id, FacultyRequest req) {
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));

        String empCode = req.employeeCode().trim().toUpperCase();
        facultyRepository.findByEmployeeCodeIgnoreCase(empCode).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Employee code already exists: " + empCode);
            }
        });
        String email = req.email().trim().toLowerCase();
        facultyRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Email already exists: " + email);
            }
        });

        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        applyRequest(faculty, req, dept);
        Faculty saved = facultyRepository.save(faculty);
        activityLogService.log("FACULTY_UPDATED", "Faculty", saved.getId(),
                "Updated faculty " + saved.getEmployeeCode());
        return toDto(saved);
    }

    @Transactional
    public FacultyDto archive(Integer id) {
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));
        faculty.setEmploymentStatus(FacultyStatus.ARCHIVED);
        Faculty saved = facultyRepository.save(faculty);
        activityLogService.log("FACULTY_ARCHIVED", "Faculty", id,
                "Archived faculty " + saved.getEmployeeCode());
        return toDto(saved);
    }

    @Transactional
    public FacultyDto restore(Integer id) {
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));
        faculty.setEmploymentStatus(FacultyStatus.ACTIVE);
        Faculty saved = facultyRepository.save(faculty);
        activityLogService.log("FACULTY_RESTORED", "Faculty", id,
                "Restored faculty " + saved.getEmployeeCode());
        return toDto(saved);
    }

    private void applyRequest(Faculty faculty, FacultyRequest req, Department dept) {
        faculty.setEmployeeCode(req.employeeCode().trim().toUpperCase());
        faculty.setFullName(req.fullName().trim());
        faculty.setEmail(req.email().trim().toLowerCase());
        faculty.setPhone(req.phone());
        faculty.setDepartment(dept);
        faculty.setDesignation(req.designation().trim());
        faculty.setSpecialization(req.specialization());
        faculty.setJoiningDate(req.joiningDate());
        faculty.setEmploymentStatus(req.employmentStatus() != null ? req.employmentStatus() : FacultyStatus.ACTIVE);
    }

    public FacultyDto toDto(Faculty faculty) {
        Department dept = faculty.getDepartment();
        long assignedCourses = courseRepository.findByFacultyId(faculty.getId()).size();
        return new FacultyDto(
                faculty.getId(),
                faculty.getEmployeeCode(),
                faculty.getFullName(),
                faculty.getEmail(),
                faculty.getPhone(),
                dept != null ? dept.getId() : null,
                dept != null ? dept.getName() : null,
                dept != null ? dept.getCode() : null,
                faculty.getDesignation(),
                faculty.getSpecialization(),
                faculty.getJoiningDate(),
                faculty.getEmploymentStatus(),
                assignedCourses,
                faculty.getCreatedAt()
        );
    }
}
