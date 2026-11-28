package com.example.ucs067.studentmanagement.service;

import java.time.LocalDate;
import java.util.List;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.EnrollmentRequest;
import com.example.ucs067.studentmanagement.dto.response.EnrollmentDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.exception.BadRequestException;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final AcademicCourseRepository courseRepository;
    private final ActivityLogService activityLogService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            AcademicCourseRepository courseRepository,
            ActivityLogService activityLogService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentDto> list(Integer studentId, Integer courseId, CourseEnrollmentStatus status, Pageable pageable) {
        Specification<Enrollment> spec = Specification.where((root, q, cb) -> cb.conjunction());
        if (SecurityUtils.isStudent()) {
            Integer currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null) {
                return Page.empty(pageable);
            }
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("student", JoinType.INNER).get("id"), currentStudentId));
        } else if (studentId != null) {
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("student", JoinType.INNER).get("id"), studentId));
        }
        if (courseId != null) {
            spec = spec.and((root, q, cb) ->
                    cb.equal(root.join("academicCourse", JoinType.INNER).get("id"), courseId));
        }
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        return enrollmentRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> getByStudent(Integer studentId) {
        if (SecurityUtils.isStudent() && !studentId.equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Students can only view their own enrollments");
        }
        return enrollmentRepository.findByStudentIdWithDetails(studentId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> getEnrolledStudentsForCourse(Integer courseId) {
        return enrollmentRepository.findByCourseIdAndStatusWithStudents(courseId, CourseEnrollmentStatus.ENROLLED)
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public EnrollmentDto enroll(EnrollmentRequest req) {
        if (SecurityUtils.isStudent()) {
            Integer currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null || !currentStudentId.equals(req.studentId())) {
                throw new ForbiddenException("Students can only enroll themselves");
            }
        }

        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (student.getEnrollmentStatus() == EnrollmentStatus.ARCHIVED
                || student.getEnrollmentStatus() == EnrollmentStatus.INACTIVE) {
            throw new BadRequestException("Cannot enroll an inactive or archived student");
        }

        AcademicCourse course = courseRepository.findById(req.academicCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        if (course.getStatus() != RecordStatus.ACTIVE) {
            throw new BadRequestException("Cannot enroll into an archived or inactive course");
        }

        String year = req.academicYear().trim();
        var existingOpt = enrollmentRepository.findByStudentIdAndAcademicCourseIdAndSemesterAndAcademicYear(
                student.getId(), course.getId(), req.semester(), year);

        if (existingOpt.isPresent()) {
            Enrollment existing = existingOpt.get();
            if (existing.getStatus() != CourseEnrollmentStatus.CANCELLED) {
                throw new ConflictException("Student is already enrolled in this course for the selected semester");
            }
            checkCourseCapacity(course);
            existing.setStatus(CourseEnrollmentStatus.ENROLLED);
            existing.setEnrollmentDate(LocalDate.now());
            Enrollment saved = enrollmentRepository.save(existing);
            activityLogService.log("ENROLLMENT_REACTIVATED", "Enrollment", saved.getId(),
                    "Re-enrolled " + student.getName() + " in " + course.getCourseCode());
            return toDto(saved);
        }

        checkCourseCapacity(course);

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setAcademicCourse(course);
        enrollment.setSemester(req.semester());
        enrollment.setAcademicYear(year);
        enrollment.setEnrollmentDate(LocalDate.now());
        enrollment.setStatus(CourseEnrollmentStatus.ENROLLED);

        Enrollment saved = enrollmentRepository.save(enrollment);
        activityLogService.log("STUDENT_ENROLLED", "Enrollment", saved.getId(),
                "Enrolled " + student.getName() + " in " + course.getCourseCode());
        return toDto(saved);
    }

    @Transactional
    public EnrollmentDto cancel(Integer enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found"));

        if (SecurityUtils.isStudent() && !enrollment.getStudent().getId().equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Cannot cancel another student's enrollment");
        }

        enrollment.setStatus(CourseEnrollmentStatus.CANCELLED);
        Enrollment saved = enrollmentRepository.save(enrollment);
        activityLogService.log("ENROLLMENT_CANCELLED", "Enrollment", enrollmentId,
                "Cancelled enrollment for " + enrollment.getStudent().getName()
                        + " in " + enrollment.getAcademicCourse().getCourseCode());
        return toDto(saved);
    }

    private void checkCourseCapacity(AcademicCourse course) {
        long currentCount = enrollmentRepository.countByAcademicCourseIdAndStatus(
                course.getId(), CourseEnrollmentStatus.ENROLLED);
        if (currentCount >= course.getMaxCapacity()) {
            throw new ConflictException("Course capacity reached (" + course.getMaxCapacity() + " seats)");
        }
    }

    public EnrollmentDto toDto(Enrollment e) {
        Student s = e.getStudent();
        AcademicCourse c = e.getAcademicCourse();
        return new EnrollmentDto(
                e.getId(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                c.getDepartment() != null ? c.getDepartment().getName() : null,
                c.getCredits(),
                e.getSemester(),
                e.getAcademicYear(),
                e.getEnrollmentDate(),
                e.getStatus(),
                e.getCreatedAt()
        );
    }
}
