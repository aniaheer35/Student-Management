package com.example.ucs067.studentmanagement.service;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.AcademicCourseRequest;
import com.example.ucs067.studentmanagement.dto.response.AcademicCourseDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AcademicCourseService {

    private final AcademicCourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final FacultyRepository facultyRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ActivityLogService activityLogService;

    public AcademicCourseService(
            AcademicCourseRepository courseRepository,
            DepartmentRepository departmentRepository,
            FacultyRepository facultyRepository,
            EnrollmentRepository enrollmentRepository,
            ActivityLogService activityLogService) {
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.facultyRepository = facultyRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public Page<AcademicCourseDto> list(
            String search,
            Integer departmentId,
            Integer semester,
            Integer facultyId,
            boolean includeArchived,
            Pageable pageable) {

        Specification<AcademicCourse> spec = Specification.where((root, q, cb) -> cb.conjunction());
        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("courseCode")), like),
                    cb.like(cb.lower(root.get("courseName")), like)
            ));
        }
        if (departmentId != null) {
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("department", JoinType.LEFT).get("id"), departmentId));
        }
        if (semester != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("semester"), semester));
        }
        if (facultyId != null) {
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("faculty", JoinType.LEFT).get("id"), facultyId));
        }
        if (!includeArchived) {
            spec = spec.and((root, q, cb) -> cb.notEqual(root.get("status"), RecordStatus.ARCHIVED));
        }
        return courseRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<AcademicCourseDto> listByFaculty(Integer facultyId) {
        return courseRepository.findByFacultyId(facultyId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AcademicCourseDto getById(Integer id) {
        AcademicCourse course = courseRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        return toDto(course);
    }

    @Transactional
    public AcademicCourseDto create(AcademicCourseRequest req) {
        String code = req.courseCode().trim().toUpperCase();
        if (courseRepository.existsByCourseCodeIgnoreCase(code)) {
            throw new ConflictException("Course code already exists: " + code);
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Faculty faculty = resolveFaculty(req.facultyId());

        AcademicCourse course = new AcademicCourse();
        applyRequest(course, req, code, dept, faculty);
        AcademicCourse saved = courseRepository.save(course);
        activityLogService.log("COURSE_CREATED", "AcademicCourse", saved.getId(),
                "Created course " + saved.getCourseCode() + " - " + saved.getCourseName());
        return toDto(saved);
    }

    @Transactional
    public AcademicCourseDto update(Integer id, AcademicCourseRequest req) {
        AcademicCourse course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        String code = req.courseCode().trim().toUpperCase();
        courseRepository.findByCourseCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Course code already exists: " + code);
            }
        });
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Faculty faculty = resolveFaculty(req.facultyId());

        applyRequest(course, req, code, dept, faculty);
        AcademicCourse saved = courseRepository.save(course);
        activityLogService.log("COURSE_UPDATED", "AcademicCourse", saved.getId(),
                "Updated course " + saved.getCourseCode());
        return toDto(saved);
    }

    @Transactional
    public AcademicCourseDto archive(Integer id) {
        AcademicCourse course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        course.setStatus(RecordStatus.ARCHIVED);
        AcademicCourse saved = courseRepository.save(course);
        activityLogService.log("COURSE_ARCHIVED", "AcademicCourse", id,
                "Archived course " + saved.getCourseCode());
        return toDto(saved);
    }

    @Transactional
    public AcademicCourseDto restore(Integer id) {
        AcademicCourse course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        course.setStatus(RecordStatus.ACTIVE);
        AcademicCourse saved = courseRepository.save(course);
        activityLogService.log("COURSE_RESTORED", "AcademicCourse", id,
                "Restored course " + saved.getCourseCode());
        return toDto(saved);
    }

    private Faculty resolveFaculty(Integer facultyId) {
        if (facultyId == null) {
            return null;
        }
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));
    }

    private void applyRequest(AcademicCourse course, AcademicCourseRequest req, String code,
                              Department dept, Faculty faculty) {
        course.setCourseCode(code);
        course.setCourseName(req.courseName().trim());
        course.setDescription(req.description());
        course.setDepartment(dept);
        course.setFaculty(faculty);
        course.setCredits(req.credits());
        course.setSemester(req.semester());
        course.setAcademicYear(req.academicYear().trim());
        course.setMaxCapacity(req.maxCapacity());
        course.setStatus(req.status() != null ? req.status() : RecordStatus.ACTIVE);
    }

    public AcademicCourseDto toDto(AcademicCourse course) {
        Department dept = course.getDepartment();
        Faculty faculty = course.getFaculty();
        long enrolled = enrollmentRepository.countByAcademicCourseIdAndStatus(
                course.getId(), CourseEnrollmentStatus.ENROLLED);
        return new AcademicCourseDto(
                course.getId(),
                course.getCourseCode(),
                course.getCourseName(),
                course.getDescription(),
                dept != null ? dept.getId() : null,
                dept != null ? dept.getName() : null,
                dept != null ? dept.getCode() : null,
                faculty != null ? faculty.getId() : null,
                faculty != null ? faculty.getFullName() : null,
                course.getCredits(),
                course.getSemester(),
                course.getAcademicYear(),
                course.getMaxCapacity(),
                enrolled,
                course.getStatus(),
                course.getCreatedAt()
        );
    }
}
