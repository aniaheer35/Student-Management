package com.example.ucs067.studentmanagement.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.BulkGradeRequest;
import com.example.ucs067.studentmanagement.dto.request.ExaminationRequest;
import com.example.ucs067.studentmanagement.dto.response.ExaminationDto;
import com.example.ucs067.studentmanagement.dto.response.GradeDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.entity.Examination;
import com.example.ucs067.studentmanagement.entity.Grade;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.exception.BadRequestException;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.ExaminationRepository;
import com.example.ucs067.studentmanagement.repository.GradeRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final GradeRepository gradeRepository;
    private final AcademicCourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public ExaminationService(
            ExaminationRepository examinationRepository,
            GradeRepository gradeRepository,
            AcademicCourseRepository courseRepository,
            StudentRepository studentRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.examinationRepository = examinationRepository;
        this.gradeRepository = gradeRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<ExaminationDto> listExaminations(Integer courseId) {
        List<Examination> exams = courseId != null
                ? examinationRepository.findByAcademicCourseId(courseId)
                : examinationRepository.findAllWithCourseDetails();

        if (SecurityUtils.isFaculty()) {
            Integer facultyId = SecurityUtils.getCurrentFacultyId();
            exams = exams.stream()
                    .filter(e -> e.getAcademicCourse().getFaculty() != null
                            && e.getAcademicCourse().getFaculty().getId().equals(facultyId))
                    .toList();
        }
        return exams.stream().map(this::toExamDto).toList();
    }

    @Transactional
    public ExaminationDto createExamination(ExaminationRequest req) {
        if (req.passingMarks().compareTo(req.maxMarks()) > 0) {
            throw new BadRequestException("Passing marks cannot exceed maximum marks");
        }
        AcademicCourse course = courseRepository.findByIdWithDetails(req.academicCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        verifyFacultyCourseAccess(course);

        Examination exam = new Examination();
        exam.setName(req.name().trim());
        exam.setExamType(req.examType());
        exam.setAcademicCourse(course);
        exam.setSemester(req.semester());
        exam.setAcademicYear(req.academicYear().trim());
        exam.setExamDate(req.examDate());
        exam.setMaxMarks(req.maxMarks());
        exam.setPassingMarks(req.passingMarks());
        exam.setWeightage(req.weightage());
        exam.setResultsPublished(false);

        Examination saved = examinationRepository.save(exam);
        activityLogService.log("EXAM_CREATED", "Examination", saved.getId(),
                "Created examination " + saved.getName() + " for " + course.getCourseCode());
        return toExamDto(saved);
    }

    @Transactional
    public List<GradeDto> saveGrades(BulkGradeRequest req) {
        Examination exam = examinationRepository.findByIdWithDetails(req.examinationId())
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found"));
        verifyFacultyCourseAccess(exam.getAcademicCourse());

        Integer userId = SecurityUtils.getCurrentUserId();
        User grader = userId != null ? userRepository.findById(userId).orElse(null) : null;

        List<GradeDto> savedGrades = new ArrayList<>();
        for (BulkGradeRequest.Entry entry : req.entries()) {
            if (entry.marksObtained().compareTo(BigDecimal.ZERO) < 0
                    || entry.marksObtained().compareTo(exam.getMaxMarks()) > 0) {
                throw new BadRequestException(
                        "Marks must be between 0 and " + exam.getMaxMarks() + " for student " + entry.studentId());
            }

            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + entry.studentId()));

            Grade grade = gradeRepository.findByExaminationIdAndStudentId(exam.getId(), student.getId())
                    .orElseGet(() -> {
                        Grade g = new Grade();
                        g.setExamination(exam);
                        g.setStudent(student);
                        return g;
                    });

            BigDecimal percentage = entry.marksObtained()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(exam.getMaxMarks(), 2, RoundingMode.HALF_UP);
            boolean passed = entry.marksObtained().compareTo(exam.getPassingMarks()) >= 0;

            grade.setMarksObtained(entry.marksObtained());
            grade.setPercentage(percentage);
            grade.setLetterGrade(computeLetterGrade(percentage));
            grade.setPassed(passed);
            grade.setRemarks(entry.remarks());
            grade.setGradedBy(grader);

            savedGrades.add(toGradeDto(gradeRepository.save(grade)));
        }

        activityLogService.log("GRADES_SAVED", "Examination", exam.getId(),
                "Saved " + savedGrades.size() + " grade records for " + exam.getName());
        return savedGrades;
    }

    @Transactional
    public ExaminationDto publishResults(Integer examId) {
        Examination exam = examinationRepository.findByIdWithDetails(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found"));
        verifyFacultyCourseAccess(exam.getAcademicCourse());

        exam.setResultsPublished(true);
        Examination saved = examinationRepository.save(exam);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseIdAndStatusWithStudents(
                exam.getAcademicCourse().getId(), CourseEnrollmentStatus.ENROLLED);
        for (Enrollment enrollment : enrollments) {
            User studentUser = enrollment.getStudent().getUser();
            if (studentUser != null) {
                notificationService.notifyUser(
                        studentUser,
                        "Results Published: " + exam.getName(),
                        "Examination results for " + exam.getAcademicCourse().getCourseCode()
                                + " (" + exam.getName() + ") are now available.",
                        "EXAM_RESULT",
                        "/grades"
                );
            }
        }

        activityLogService.log("RESULTS_PUBLISHED", "Examination", examId,
                "Published examination results for " + exam.getName());
        return toExamDto(saved);
    }

    @Transactional(readOnly = true)
    public List<GradeDto> getGradesForExam(Integer examId) {
        Examination exam = examinationRepository.findByIdWithDetails(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found"));
        if (SecurityUtils.isStudent() && !exam.isResultsPublished()) {
            throw new ForbiddenException("Examination results have not been published yet");
        }
        return gradeRepository.findByExaminationIdWithDetails(examId).stream().map(this::toGradeDto).toList();
    }

    @Transactional(readOnly = true)
    public List<GradeDto> getGradesForStudent(Integer studentId) {
        if (SecurityUtils.isStudent() && !studentId.equals(SecurityUtils.getCurrentStudentId())) {
            throw new ForbiddenException("Students can only view their own grades");
        }
        List<Grade> grades = SecurityUtils.isStudent()
                ? gradeRepository.findPublishedByStudentIdWithDetails(studentId)
                : gradeRepository.findByStudentIdWithDetails(studentId);
        return grades.stream().map(this::toGradeDto).toList();
    }

    private void verifyFacultyCourseAccess(AcademicCourse course) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        if (SecurityUtils.isFaculty()) {
            Integer currentFacultyId = SecurityUtils.getCurrentFacultyId();
            if (currentFacultyId == null || course.getFaculty() == null
                    || !course.getFaculty().getId().equals(currentFacultyId)) {
                throw new ForbiddenException("Faculty members can only manage exams and grades for assigned courses");
            }
            return;
        }
        throw new ForbiddenException("Only administrators or assigned faculty can manage examinations");
    }

    public static String computeLetterGrade(BigDecimal percentage) {
        double pct = percentage.doubleValue();
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B+";
        if (pct >= 60) return "B";
        if (pct >= 50) return "C";
        if (pct >= 40) return "D";
        return "F";
    }

    public ExaminationDto toExamDto(Examination e) {
        long gradedCount = gradeRepository.findByExaminationIdWithDetails(e.getId()).size();
        return new ExaminationDto(
                e.getId(),
                e.getName(),
                e.getExamType(),
                e.getAcademicCourse().getId(),
                e.getAcademicCourse().getCourseCode(),
                e.getAcademicCourse().getCourseName(),
                e.getSemester(),
                e.getAcademicYear(),
                e.getExamDate(),
                e.getMaxMarks(),
                e.getPassingMarks(),
                e.getWeightage(),
                e.isResultsPublished(),
                gradedCount
        );
    }

    public GradeDto toGradeDto(Grade g) {
        Examination e = g.getExamination();
        AcademicCourse c = e.getAcademicCourse();
        Student s = g.getStudent();
        return new GradeDto(
                g.getId(),
                e.getId(),
                e.getName(),
                e.getExamType(),
                e.getExamDate(),
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                e.getSemester(),
                e.getAcademicYear(),
                s.getId(),
                s.getName(),
                s.getRollNumber(),
                g.getMarksObtained(),
                e.getMaxMarks(),
                e.getPassingMarks(),
                g.getPercentage(),
                g.getLetterGrade(),
                g.isPassed(),
                e.isResultsPublished(),
                g.getRemarks()
        );
    }
}
