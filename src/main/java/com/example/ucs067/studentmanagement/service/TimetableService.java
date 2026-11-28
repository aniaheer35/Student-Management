package com.example.ucs067.studentmanagement.service;

import java.time.LocalTime;
import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.TimetableEntryRequest;
import com.example.ucs067.studentmanagement.dto.response.TimetableEntryDto;
import com.example.ucs067.studentmanagement.entity.AcademicCourse;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.entity.Enrollment;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.entity.TimetableEntry;
import com.example.ucs067.studentmanagement.enums.CourseEnrollmentStatus;
import com.example.ucs067.studentmanagement.exception.BadRequestException;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.EnrollmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.TimetableEntryRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimetableService {

    private final TimetableEntryRepository timetableRepository;
    private final AcademicCourseRepository courseRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ActivityLogService activityLogService;

    public TimetableService(
            TimetableEntryRepository timetableRepository,
            AcademicCourseRepository courseRepository,
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            EnrollmentRepository enrollmentRepository,
            ActivityLogService activityLogService) {
        this.timetableRepository = timetableRepository;
        this.courseRepository = courseRepository;
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryDto> list(Integer departmentId, Integer semester, Integer facultyId) {
        List<TimetableEntry> entries;
        if (SecurityUtils.isStudent()) {
            Integer studentId = SecurityUtils.getCurrentStudentId();
            if (studentId == null) {
                return List.of();
            }
            List<Integer> courseIds = enrollmentRepository.findByStudentIdWithDetails(studentId).stream()
                    .filter(e -> e.getStatus() == CourseEnrollmentStatus.ENROLLED)
                    .map(e -> e.getAcademicCourse().getId())
                    .toList();
            if (courseIds.isEmpty()) {
                return List.of();
            }
            entries = timetableRepository.findByCourseIdsWithDetails(courseIds);
        } else {
            entries = timetableRepository.findAllWithDetails();
        }

        return entries.stream()
                .filter(t -> departmentId == null || t.getDepartment().getId().equals(departmentId))
                .filter(t -> semester == null || t.getSemester().equals(semester))
                .filter(t -> facultyId == null || (t.getFaculty() != null && t.getFaculty().getId().equals(facultyId)))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public TimetableEntryDto create(TimetableEntryRequest req) {
        return saveOrUpdate(null, req);
    }

    @Transactional
    public TimetableEntryDto update(Integer id, TimetableEntryRequest req) {
        return saveOrUpdate(id, req);
    }

    @Transactional
    public void delete(Integer id) {
        TimetableEntry entry = timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found"));
        timetableRepository.delete(entry);
        activityLogService.log("TIMETABLE_DELETED", "TimetableEntry", id,
                "Deleted timetable entry #" + id);
    }

    private TimetableEntryDto saveOrUpdate(Integer existingId, TimetableEntryRequest req) {
        if (!req.startTime().isBefore(req.endTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        AcademicCourse course = courseRepository.findByIdWithDetails(req.academicCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Faculty faculty = req.facultyId() != null
                ? facultyRepository.findById(req.facultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"))
                : course.getFaculty();

        String classroom = req.classroom().trim();
        String term = req.academicTerm().trim();

        List<TimetableEntry> sameDayEntries = timetableRepository.findByDayOfWeekAndAcademicTerm(req.dayOfWeek(), term);
        for (TimetableEntry other : sameDayEntries) {
            if (existingId != null && other.getId().equals(existingId)) {
                continue;
            }
            if (!timesOverlap(req.startTime(), req.endTime(), other.getStartTime(), other.getEndTime())) {
                continue;
            }
            if (other.getClassroom().equalsIgnoreCase(classroom)) {
                throw new ConflictException("Classroom conflict: " + classroom + " is already booked on "
                        + req.dayOfWeek() + " (" + other.getStartTime() + " - " + other.getEndTime() + ")");
            }
            if (faculty != null && other.getFaculty() != null && other.getFaculty().getId().equals(faculty.getId())) {
                throw new ConflictException("Faculty conflict: " + faculty.getFullName() + " already teaches "
                        + other.getAcademicCourse().getCourseCode() + " at this time");
            }
            if (other.getDepartment().getId().equals(dept.getId()) && other.getSemester().equals(req.semester())) {
                throw new ConflictException("Student group conflict: " + dept.getCode() + " Semester "
                        + req.semester() + " already has " + other.getAcademicCourse().getCourseCode()
                        + " scheduled at this time");
            }
        }

        TimetableEntry entry = existingId != null
                ? timetableRepository.findById(existingId)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found"))
                : new TimetableEntry();

        entry.setAcademicCourse(course);
        entry.setFaculty(faculty);
        entry.setDepartment(dept);
        entry.setSemester(req.semester());
        entry.setAcademicTerm(term);
        entry.setDayOfWeek(req.dayOfWeek());
        entry.setStartTime(req.startTime());
        entry.setEndTime(req.endTime());
        entry.setClassroom(classroom);

        TimetableEntry saved = timetableRepository.save(entry);
        activityLogService.log(existingId == null ? "TIMETABLE_CREATED" : "TIMETABLE_UPDATED",
                "TimetableEntry", saved.getId(),
                "Scheduled " + course.getCourseCode() + " on " + saved.getDayOfWeek()
                        + " " + saved.getStartTime() + "-" + saved.getEndTime() + " (" + classroom + ")");
        return toDto(saved);
    }

    private boolean timesOverlap(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }

    public TimetableEntryDto toDto(TimetableEntry t) {
        AcademicCourse c = t.getAcademicCourse();
        Faculty f = t.getFaculty();
        Department d = t.getDepartment();
        return new TimetableEntryDto(
                t.getId(),
                c.getId(),
                c.getCourseCode(),
                c.getCourseName(),
                f != null ? f.getId() : null,
                f != null ? f.getFullName() : null,
                d.getId(),
                d.getCode(),
                d.getName(),
                t.getSemester(),
                t.getAcademicTerm(),
                t.getDayOfWeek(),
                t.getStartTime(),
                t.getEndTime(),
                t.getClassroom()
        );
    }
}
