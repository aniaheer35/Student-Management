package com.example.ucs067.studentmanagement.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.dto.request.ChangePasswordRequest;
import com.example.ucs067.studentmanagement.dto.request.CreateUserRequest;
import com.example.ucs067.studentmanagement.dto.request.UpdateUserRequest;
import com.example.ucs067.studentmanagement.dto.response.UserProfileDto;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.entity.Role;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.enums.RoleName;
import com.example.ucs067.studentmanagement.exception.BadRequestException;
import com.example.ucs067.studentmanagement.exception.ConflictException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.RoleRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public Page<UserProfileDto> listUsers(String search, RoleName role, Pageable pageable) {
        Specification<User> spec = Specification.where((root, q, cb) -> cb.conjunction());
        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("username")), like),
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(cb.lower(root.get("fullName")), like)
            ));
        }
        if (role != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.join("roles").get("name"), role));
        }
        return userRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public UserProfileDto getById(Integer id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toDto(user);
    }

    @Transactional(readOnly = true)
    public UserProfileDto getByUsername(String username) {
        User user = userRepository.findByUsernameOrEmail(username)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
        return toDto(user);
    }

    @Transactional
    public UserProfileDto createUser(CreateUserRequest req) {
        if (userRepository.existsByUsernameIgnoreCase(req.username().trim())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ConflictException("Email already exists");
        }

        Role role = roleRepository.findByName(req.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + req.role()));

        User user = new User();
        user.setUsername(req.username().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setFullName(req.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setActive(true);
        user.getRoles().add(role);

        User saved = userRepository.save(user);
        linkAssociations(saved, req.studentId(), req.facultyId());

        activityLogService.log("USER_CREATED", "User", saved.getId(),
                "Created user account " + saved.getUsername() + " with role " + req.role());
        return toDto(saved);
    }

    @Transactional
    public UserProfileDto updateUser(Integer id, UpdateUserRequest req) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String normalizedEmail = req.email().trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Email is already used by another account");
            }
        });

        boolean currentlyAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        boolean willRemainAdmin = req.role() == RoleName.ROLE_ADMIN;
        boolean willBeActive = req.active() == null || req.active();

        if (currentlyAdmin && user.isActive() && (!willRemainAdmin || !willBeActive)) {
            long activeAdmins = userRepository.countActiveUsersByRole(RoleName.ROLE_ADMIN);
            if (activeAdmins <= 1) {
                throw new BadRequestException("Cannot remove or deactivate the last active administrator");
            }
        }

        Role newRole = roleRepository.findByName(req.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));

        user.setEmail(normalizedEmail);
        user.setFullName(req.fullName().trim());
        if (req.active() != null) {
            user.setActive(req.active());
        }
        user.getRoles().clear();
        user.getRoles().add(newRole);

        User saved = userRepository.save(user);
        linkAssociations(saved, req.studentId(), req.facultyId());

        activityLogService.log("USER_UPDATED", "User", saved.getId(),
                "Updated user " + saved.getUsername() + " (role=" + req.role() + ", active=" + saved.isActive() + ")");
        return toDto(saved);
    }

    @Transactional
    public void resetPassword(Integer userId, String newPassword) {
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 8) {
            throw new BadRequestException("Password must be at least 8 characters");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        activityLogService.log("PASSWORD_RESET", "User", userId,
                "Administrator reset password for user " + user.getUsername());
    }

    @Transactional
    public void changeOwnPassword(Integer currentUserId, ChangePasswordRequest req) {
        if (currentUserId == null) {
            throw new BadRequestException("Password change is only supported for database user accounts");
        }
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        activityLogService.log("PASSWORD_CHANGED", "User", currentUserId,
                "User " + user.getUsername() + " changed their password");
    }

    private void linkAssociations(User user, Integer studentId, Integer facultyId) {
        if (studentId != null) {
            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
            studentRepository.findByUserId(user.getId()).ifPresent(prev -> {
                if (!prev.getId().equals(studentId)) {
                    prev.setUser(null);
                    studentRepository.save(prev);
                }
            });
            student.setUser(user);
            studentRepository.save(student);
        }
        if (facultyId != null) {
            Faculty faculty = facultyRepository.findById(facultyId)
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty member not found"));
            facultyRepository.findByUserId(user.getId()).ifPresent(prev -> {
                if (!prev.getId().equals(facultyId)) {
                    prev.setUser(null);
                    facultyRepository.save(prev);
                }
            });
            faculty.setUser(user);
            facultyRepository.save(faculty);
        }
    }

    public UserProfileDto toDto(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .collect(Collectors.toSet());
        Integer studentId = studentRepository.findByUserId(user.getId()).map(Student::getId).orElse(null);
        Integer facultyId = facultyRepository.findByUserId(user.getId()).map(Faculty::getId).orElse(null);
        return new UserProfileDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.isActive(),
                roles,
                studentId,
                facultyId,
                user.getCreatedAt()
        );
    }
}
