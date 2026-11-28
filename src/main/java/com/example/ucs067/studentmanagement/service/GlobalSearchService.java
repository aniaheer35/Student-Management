package com.example.ucs067.studentmanagement.service;

import java.util.List;

import com.example.ucs067.studentmanagement.dto.response.GlobalSearchDto;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import com.example.ucs067.studentmanagement.enums.FacultyStatus;
import com.example.ucs067.studentmanagement.enums.RecordStatus;
import com.example.ucs067.studentmanagement.repository.AcademicCourseRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class GlobalSearchService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicCourseRepository courseRepository;
    private final AnnouncementService announcementService;

    public GlobalSearchService(
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            DepartmentRepository departmentRepository,
            AcademicCourseRepository courseRepository,
            AnnouncementService announcementService) {
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.announcementService = announcementService;
    }

    @Transactional(readOnly = true)
    public GlobalSearchDto search(String query) {
        if (!StringUtils.hasText(query)) {
            return new GlobalSearchDto(List.of(), List.of(), List.of(), List.of(), List.of());
        }
        String q = query.trim().toLowerCase();

        List<GlobalSearchDto.SearchItem> students = List.of();
        if (SecurityUtils.isAdmin() || SecurityUtils.isFaculty()) {
            students = studentRepository.findAll().stream()
                    .filter(s -> s.getEnrollmentStatus() != EnrollmentStatus.ARCHIVED)
                    .filter(s -> s.getName().toLowerCase().contains(q)
                            || s.getEmail().toLowerCase().contains(q)
                            || (s.getRollNumber() != null && s.getRollNumber().toLowerCase().contains(q)))
                    .limit(5)
                    .map(s -> new GlobalSearchDto.SearchItem(
                            s.getId(),
                            s.getName(),
                            (s.getRollNumber() != null ? s.getRollNumber() + " • " : "") + s.getEmail(),
                            "/students/" + s.getId()))
                    .toList();
        } else if (SecurityUtils.isStudent() && SecurityUtils.getCurrentStudentId() != null) {
            students = studentRepository.findById(SecurityUtils.getCurrentStudentId())
                    .filter(s -> s.getName().toLowerCase().contains(q))
                    .map(s -> List.of(new GlobalSearchDto.SearchItem(
                            s.getId(), s.getName(), s.getRollNumber(), "/students/" + s.getId())))
                    .orElse(List.of());
        }

        List<GlobalSearchDto.SearchItem> faculty = facultyRepository.findAll().stream()
                .filter(f -> f.getEmploymentStatus() != FacultyStatus.ARCHIVED)
                .filter(f -> f.getFullName().toLowerCase().contains(q)
                        || f.getEmployeeCode().toLowerCase().contains(q)
                        || (f.getSpecialization() != null && f.getSpecialization().toLowerCase().contains(q)))
                .limit(5)
                .map(f -> new GlobalSearchDto.SearchItem(
                        f.getId(),
                        f.getFullName(),
                        f.getEmployeeCode() + " • " + f.getDesignation(),
                        "/faculty/" + f.getId()))
                .toList();

        List<GlobalSearchDto.SearchItem> departments = departmentRepository.findAll().stream()
                .filter(d -> d.getStatus() != RecordStatus.ARCHIVED)
                .filter(d -> d.getName().toLowerCase().contains(q) || d.getCode().toLowerCase().contains(q))
                .limit(5)
                .map(d -> new GlobalSearchDto.SearchItem(
                        d.getId(), d.getName(), d.getCode(), "/departments"))
                .toList();

        List<GlobalSearchDto.SearchItem> courses = courseRepository.findAll().stream()
                .filter(c -> c.getStatus() != RecordStatus.ARCHIVED)
                .filter(c -> c.getCourseName().toLowerCase().contains(q) || c.getCourseCode().toLowerCase().contains(q))
                .limit(5)
                .map(c -> new GlobalSearchDto.SearchItem(
                        c.getId(), c.getCourseName(), c.getCourseCode() + " • Sem " + c.getSemester(), "/courses"))
                .toList();

        List<GlobalSearchDto.SearchItem> announcements = announcementService
                .list(q, AnnouncementStatus.PUBLISHED).stream()
                .limit(5)
                .map(a -> new GlobalSearchDto.SearchItem(
                        a.id(), a.title(), a.category().name(), "/announcements"))
                .toList();

        return new GlobalSearchDto(students, faculty, departments, courses, announcements);
    }
}
