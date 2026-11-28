package com.example.ucs067.studentmanagement.service;

import java.util.List;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.StudentRequest;
import com.example.ucs067.studentmanagement.dto.response.StudentDto;
import com.example.ucs067.studentmanagement.entity.AttendanceRecord;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AttendanceRecordRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.FeeRecordRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import com.example.ucs067.studentmanagement.specification.StudentSpecifications;
import com.example.ucs067.studentmanagement.util.CsvUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FeeRecordRepository feeRecordRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final ActivityLogService activityLogService;

    public StudentService(
            StudentRepository studentRepository,
            DepartmentRepository departmentRepository,
            EnrollmentRepository enrollmentRepository,
            FeeRecordRepository feeRecordRepository,
            AttendanceRecordRepository attendanceRecordRepository,
            ActivityLogService activityLogService) {
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.feeRecordRepository = feeRecordRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public Page<StudentDto> search(
            String search,
            Integer departmentId,
            Integer semester,
            EnrollmentStatus status,
            String academicYear,
            boolean includeArchived,
            Pageable pageable) {

        Specification<Student> spec = StudentSpecifications.filter(
                search, departmentId, semester, status, academicYear, includeArchived);
        return studentRepository.findAll(spec, pageable).map(s -> toDto(s, false));
    }

    @Transactional(readOnly = true)
    public StudentDto getById(Integer id) {
        Student student = studentRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (SecurityUtils.isStudent()) {
            Integer currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null || !currentStudentId.equals(id)) {
                throw new ForbiddenException("Students can only access their own profile");
            }
        }
        return toDto(student, true);
    }

    @Transactional
    public StudentDto create(StudentRequest req) {
        String email = req.email().trim().toLowerCase();
        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A student with this email already exists");
        }
        String roll = StringUtils.hasText(req.rollNumber()) ? req.rollNumber().trim().toUpperCase() : null;
        if (roll != null && studentRepository.existsByRollNumber(roll)) {
            throw new ConflictException("Roll number already exists: " + roll);
        }

        Department dept = resolveDepartment(req.departmentId());
        Student student = new Student();
        applyRequest(student, req, dept, roll, email);
        Student saved = studentRepository.save(student);
        activityLogService.log("STUDENT_CREATED", "Student", saved.getId(),
                "Created student " + saved.getName() + (roll != null ? " (" + roll + ")" : ""));
        return toDto(saved, true);
    }

    @Transactional
    public StudentDto update(Integer id, StudentRequest req) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        String email = req.email().trim().toLowerCase();
        studentRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Email is already assigned to another student");
            }
        });

        String roll = StringUtils.hasText(req.rollNumber()) ? req.rollNumber().trim().toUpperCase() : null;
        if (roll != null) {
            studentRepository.findByRollNumber(roll).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new ConflictException("Roll number is already assigned to another student");
                }
            });
        }

        Department dept = resolveDepartment(req.departmentId());
        applyRequest(student, req, dept, roll, email);
        Student saved = studentRepository.save(student);
        activityLogService.log("STUDENT_UPDATED", "Student", saved.getId(),
                "Updated student " + saved.getName());
        return toDto(saved, true);
    }

    @Transactional
    public StudentDto archive(Integer id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        student.setEnrollmentStatus(EnrollmentStatus.ARCHIVED);
        Student saved = studentRepository.save(student);
        activityLogService.log("STUDENT_ARCHIVED", "Student", id,
                "Archived student " + saved.getName());
        return toDto(saved, true);
    }

    @Transactional
    public StudentDto restore(Integer id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        student.setEnrollmentStatus(EnrollmentStatus.ACTIVE);
        Student saved = studentRepository.save(student);
        activityLogService.log("STUDENT_RESTORED", "Student", id,
                "Restored student " + saved.getName());
        return toDto(saved, true);
    }

    @Transactional
    public void delete(Integer id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (enrollmentRepository.existsByStudentId(id) || feeRecordRepository.existsByStudentId(id)) {
            throw new ConflictException(
                    "Cannot permanently delete student with existing enrollments or fee records. Archive the student instead.");
        }
        studentRepository.delete(student);
        activityLogService.log("STUDENT_DELETED", "Student", id,
                "Deleted student " + student.getName());
    }

    @Transactional(readOnly = true)
    public String exportCsv(String search, Integer departmentId, Integer semester, EnrollmentStatus status) {
        Specification<Student> spec = StudentSpecifications.filter(search, departmentId, semester, status, null, false);
        List<Student> students = studentRepository.findAll(spec);

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Roll Number,Name,Email,Phone,Department,Program,Semester,Academic Year,Status,Attendance %\n");
        for (Student s : students) {
            StudentDto dto = toDto(s, false);
            sb.append(CsvUtils.escapeCell(dto.id())).append(',')
                    .append(CsvUtils.escapeCell(dto.rollNumber())).append(',')
                    .append(CsvUtils.escapeCell(dto.name())).append(',')
                    .append(CsvUtils.escapeCell(dto.email())).append(',')
                    .append(CsvUtils.escapeCell(dto.phone())).append(',')
                    .append(CsvUtils.escapeCell(dto.departmentName())).append(',')
                    .append(CsvUtils.escapeCell(dto.program())).append(',')
                    .append(CsvUtils.escapeCell(dto.semester())).append(',')
                    .append(CsvUtils.escapeCell(dto.academicYear())).append(',')
                    .append(CsvUtils.escapeCell(dto.enrollmentStatus())).append(',')
                    .append(CsvUtils.escapeCell(dto.attendancePercentage() != null ? dto.attendancePercentage() : "N/A"))
                    .append('\n');
        }
        return sb.toString();
    }

    private Department resolveDepartment(Integer departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    private void applyRequest(Student student, StudentRequest req, Department dept, String roll, String email) {
        student.setName(req.name().trim());
        student.setEmail(email);
        student.setRollNumber(roll);
        student.setPhone(req.phone());
        student.setDateOfBirth(req.dateOfBirth());
        student.setGender(req.gender());
        student.setDepartment(dept);
        student.setProgram(req.program());
        student.setSemester(req.semester());
        student.setAcademicYear(req.academicYear());
        student.setAdmissionDate(req.admissionDate());
        student.setAddress(req.address());
        student.setGuardianName(req.guardianName());
        student.setGuardianContact(req.guardianContact());
        student.setEnrollmentStatus(
                req.enrollmentStatus() != null ? req.enrollmentStatus() : EnrollmentStatus.ACTIVE);
    }

    public Double computeAttendancePercentage(Integer studentId) {
        List<AttendanceRecord> records = attendanceRecordRepository.findByStudentIdWithDetails(studentId);
        if (records.isEmpty()) {
            return null;
        }
        long attended = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.PRESENT
                        || r.getStatus() == AttendanceStatus.LATE
                        || r.getStatus() == AttendanceStatus.EXCUSED)
                .count();
        return Math.round((attended * 1000.0) / records.size()) / 10.0;
    }

    public StudentDto toDto(Student student, boolean includePrivateDetails) {
        Department dept = student.getDepartment();
        boolean canSeePrivate = includePrivateDetails && (SecurityUtils.isAdmin()
                || (SecurityUtils.isStudent() && student.getId().equals(SecurityUtils.getCurrentStudentId())));
        return new StudentDto(
                student.getId(),
                student.getRollNumber(),
                student.getName(),
                student.getEmail(),
                student.getPhone(),
                canSeePrivate ? student.getDateOfBirth() : null,
                canSeePrivate ? student.getGender() : null,
                dept != null ? dept.getId() : null,
                dept != null ? dept.getName() : null,
                dept != null ? dept.getCode() : null,
                student.getProgram(),
                student.getSemester(),
                student.getAcademicYear(),
                student.getAdmissionDate(),
                canSeePrivate ? student.getAddress() : null,
                canSeePrivate ? student.getGuardianName() : null,
                canSeePrivate ? student.getGuardianContact() : null,
                student.getEnrollmentStatus(),
                computeAttendancePercentage(student.getId()),
                student.getCreatedAt(),
                student.getUpdatedAt()
        );
    }
}
