package com.example.ucs067.studentmanagement.security;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.entity.Faculty;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.repository.FacultyRepository;
import com.example.ucs067.studentmanagement.repository.StudentRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean labBasicAuthEnabled;
    private final String labUsername;
    private final String labPassword;

    public CustomUserDetailsService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            FacultyRepository facultyRepository,
            PasswordEncoder passwordEncoder,
            @Value("${campusflow.lab.basic-auth.enabled:true}") boolean labBasicAuthEnabled,
            @Value("${spring.security.user.name:admin}") String labUsername,
            @Value("${spring.security.user.password:admin123}") String labPassword) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.passwordEncoder = passwordEncoder;
        this.labBasicAuthEnabled = labBasicAuthEnabled;
        this.labUsername = labUsername;
        this.labPassword = labPassword;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        Optional<User> dbUser = userRepository.findByUsernameOrEmail(identifier);
        if (dbUser.isPresent()) {
            User user = dbUser.get();
            Set<String> roleNames = user.getRoles().stream()
                    .map(r -> r.getName().name())
                    .collect(Collectors.toSet());
            List<SimpleGrantedAuthority> authorities = roleNames.stream()
                    .map(SimpleGrantedAuthority::new)
                    .toList();

            Integer studentId = studentRepository.findByUserId(user.getId())
                    .map(Student::getId)
                    .orElse(null);
            Integer facultyId = facultyRepository.findByUserId(user.getId())
                    .map(Faculty::getId)
                    .orElse(null);

            return new CampusFlowUserDetails(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getFullName(),
                    user.getPasswordHash(),
                    user.isActive(),
                    roleNames,
                    studentId,
                    facultyId,
                    authorities
            );
        }

        if (labBasicAuthEnabled && labUsername != null && labUsername.equals(identifier)
                && labPassword != null && !labPassword.isBlank()) {
            return new CampusFlowUserDetails(
                    null,
                    labUsername,
                    labUsername + "@campusflow.local",
                    "Lab Administrator",
                    passwordEncoder.encode(labPassword),
                    true,
                    Set.of("ROLE_ADMIN"),
                    null,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
            );
        }

        throw new UsernameNotFoundException("Invalid username or password");
    }
}
