package com.example.ucs067.studentmanagement.security;

import java.util.Optional;

import com.example.ucs067.studentmanagement.enums.RoleName;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<CampusFlowUserDetails> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CampusFlowUserDetails details) {
            return Optional.of(details);
        }
        return Optional.empty();
    }

    public static String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "system";
    }

    public static Integer getCurrentUserId() {
        return getCurrentUser().map(CampusFlowUserDetails::getUserId).orElse(null);
    }

    public static Integer getCurrentStudentId() {
        return getCurrentUser().map(CampusFlowUserDetails::getStudentId).orElse(null);
    }

    public static Integer getCurrentFacultyId() {
        return getCurrentUser().map(CampusFlowUserDetails::getFacultyId).orElse(null);
    }

    public static boolean hasRole(RoleName role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> role.name().equals(a.getAuthority()));
    }

    public static boolean isAdmin() {
        return hasRole(RoleName.ROLE_ADMIN);
    }

    public static boolean isFaculty() {
        return hasRole(RoleName.ROLE_FACULTY);
    }

    public static boolean isStudent() {
        return hasRole(RoleName.ROLE_STUDENT);
    }

    public static String getCurrentPrimaryRole() {
        if (isAdmin()) {
            return RoleName.ROLE_ADMIN.name();
        }
        if (isFaculty()) {
            return RoleName.ROLE_FACULTY.name();
        }
        if (isStudent()) {
            return RoleName.ROLE_STUDENT.name();
        }
        return "ANONYMOUS";
    }
}
