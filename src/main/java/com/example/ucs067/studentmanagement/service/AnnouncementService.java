package com.example.ucs067.studentmanagement.service;

import java.time.LocalDate;
import java.util.List;

import com.example.ucs067.studentmanagement.dto.request.AnnouncementRequest;
import com.example.ucs067.studentmanagement.dto.response.AnnouncementDto;
import com.example.ucs067.studentmanagement.entity.Announcement;
import com.example.ucs067.studentmanagement.entity.Department;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.AnnouncementAudience;
import com.example.ucs067.studentmanagement.enums.AnnouncementPriority;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import com.example.ucs067.studentmanagement.enums.RoleName;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.AnnouncementRepository;
import com.example.ucs067.studentmanagement.repository.DepartmentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.announcementRepository = announcementRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDto> list(String search, AnnouncementStatus status) {
        List<Announcement> list = SecurityUtils.isAdmin()
                ? announcementRepository.findAllWithDetails()
                : announcementRepository.findByStatusWithDetails(AnnouncementStatus.PUBLISHED);

        LocalDate today = LocalDate.now();
        return list.stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> !SecurityUtils.isStudent()
                        || a.getTargetAudience() == AnnouncementAudience.ALL
                        || a.getTargetAudience() == AnnouncementAudience.STUDENTS
                        || a.getTargetAudience() == AnnouncementAudience.DEPARTMENT)
                .filter(a -> !SecurityUtils.isFaculty()
                        || a.getTargetAudience() == AnnouncementAudience.ALL
                        || a.getTargetAudience() == AnnouncementAudience.FACULTY
                        || a.getTargetAudience() == AnnouncementAudience.DEPARTMENT)
                .filter(a -> SecurityUtils.isAdmin()
                        || a.getExpiryDate() == null
                        || !a.getExpiryDate().isBefore(today))
                .filter(a -> !StringUtils.hasText(search)
                        || a.getTitle().toLowerCase().contains(search.trim().toLowerCase())
                        || a.getDescription().toLowerCase().contains(search.trim().toLowerCase()))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AnnouncementDto create(AnnouncementRequest req) {
        Announcement a = new Announcement();
        applyRequest(a, req);
        Integer userId = SecurityUtils.getCurrentUserId();
        if (userId != null) {
            userRepository.findById(userId).ifPresent(a::setCreatedBy);
        }
        Announcement saved = announcementRepository.save(a);
        if (saved.getStatus() == AnnouncementStatus.PUBLISHED) {
            notifyAudience(saved);
        }
        activityLogService.log("ANNOUNCEMENT_CREATED", "Announcement", saved.getId(),
                "Created announcement: " + saved.getTitle());
        return toDto(saved);
    }

    @Transactional
    public AnnouncementDto update(Integer id, AnnouncementRequest req) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        boolean wasPublished = a.getStatus() == AnnouncementStatus.PUBLISHED;
        applyRequest(a, req);
        Announcement saved = announcementRepository.save(a);
        if (!wasPublished && saved.getStatus() == AnnouncementStatus.PUBLISHED) {
            notifyAudience(saved);
        }
        activityLogService.log("ANNOUNCEMENT_UPDATED", "Announcement", saved.getId(),
                "Updated announcement: " + saved.getTitle());
        return toDto(saved);
    }

    @Transactional
    public AnnouncementDto publish(Integer id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        a.setStatus(AnnouncementStatus.PUBLISHED);
        if (a.getPublishDate() == null) {
            a.setPublishDate(LocalDate.now());
        }
        Announcement saved = announcementRepository.save(a);
        notifyAudience(saved);
        activityLogService.log("ANNOUNCEMENT_PUBLISHED", "Announcement", id,
                "Published announcement: " + saved.getTitle());
        return toDto(saved);
    }

    @Transactional
    public AnnouncementDto archive(Integer id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        a.setStatus(AnnouncementStatus.ARCHIVED);
        Announcement saved = announcementRepository.save(a);
        activityLogService.log("ANNOUNCEMENT_ARCHIVED", "Announcement", id,
                "Archived announcement: " + saved.getTitle());
        return toDto(saved);
    }

    private void applyRequest(Announcement a, AnnouncementRequest req) {
        a.setTitle(req.title().trim());
        a.setDescription(req.description().trim());
        a.setCategory(req.category());
        a.setPriority(req.priority() != null ? req.priority() : AnnouncementPriority.NORMAL);
        a.setTargetAudience(req.targetAudience() != null ? req.targetAudience() : AnnouncementAudience.ALL);
        if (req.departmentId() != null) {
            Department dept = departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
            a.setDepartment(dept);
        } else {
            a.setDepartment(null);
        }
        AnnouncementStatus status = req.status() != null ? req.status() : AnnouncementStatus.PUBLISHED;
        a.setStatus(status);
        a.setPublishDate(req.publishDate() != null ? req.publishDate()
                : (status == AnnouncementStatus.PUBLISHED ? LocalDate.now() : null));
        a.setExpiryDate(req.expiryDate());
    }

    private void notifyAudience(Announcement announcement) {
        List<RoleName> roles = switch (announcement.getTargetAudience()) {
            case STUDENTS -> List.of(RoleName.ROLE_STUDENT);
            case FACULTY -> List.of(RoleName.ROLE_FACULTY);
            case ALL, DEPARTMENT -> List.of(RoleName.ROLE_ADMIN, RoleName.ROLE_FACULTY, RoleName.ROLE_STUDENT);
        };
        List<User> recipients = userRepository.findActiveUsersByRoles(roles);
        for (User user : recipients) {
            notificationService.notifyUser(
                    user,
                    announcement.getTitle(),
                    announcement.getDescription().length() > 160
                            ? announcement.getDescription().substring(0, 157) + "..."
                            : announcement.getDescription(),
                    "ANNOUNCEMENT",
                    "/announcements"
            );
        }
    }

    public AnnouncementDto toDto(Announcement a) {
        return new AnnouncementDto(
                a.getId(),
                a.getTitle(),
                a.getDescription(),
                a.getCategory(),
                a.getPriority(),
                a.getTargetAudience(),
                a.getDepartment() != null ? a.getDepartment().getId() : null,
                a.getDepartment() != null ? a.getDepartment().getName() : null,
                a.getCreatedBy() != null ? a.getCreatedBy().getFullName() : "CampusFlow System",
                a.getPublishDate(),
                a.getExpiryDate(),
                a.getStatus(),
                a.getCreatedAt()
        );
    }
}
