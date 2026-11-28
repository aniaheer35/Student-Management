package com.example.ucs067.studentmanagement.security;

import java.util.Collection;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class CampusFlowUserDetails implements UserDetails {

    private final Integer userId;
    private final String username;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private final boolean active;
    private final Set<String> roleNames;
    private final Integer studentId;
    private final Integer facultyId;
    private final Collection<? extends GrantedAuthority> authorities;

    public CampusFlowUserDetails(
            Integer userId,
            String username,
            String email,
            String fullName,
            String passwordHash,
            boolean active,
            Set<String> roleNames,
            Integer studentId,
            Integer facultyId,
            Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.active = active;
        this.roleNames = roleNames;
        this.studentId = studentId;
        this.facultyId = facultyId;
        this.authorities = authorities;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Set<String> getRoleNames() {
        return roleNames;
    }

    public Integer getStudentId() {
        return studentId;
    }

    public Integer getFacultyId() {
        return facultyId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
