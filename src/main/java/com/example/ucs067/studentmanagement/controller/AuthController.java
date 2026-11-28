package com.example.ucs067.studentmanagement.controller;

import java.util.Map;

import com.example.ucs067.studentmanagement.dto.request.ChangePasswordRequest;
import com.example.ucs067.studentmanagement.dto.request.LoginRequest;
import com.example.ucs067.studentmanagement.dto.response.ApiResponse;
import com.example.ucs067.studentmanagement.dto.response.UserProfileDto;
import com.example.ucs067.studentmanagement.exception.TooManyRequestsException;
import com.example.ucs067.studentmanagement.security.CampusFlowUserDetails;
import com.example.ucs067.studentmanagement.security.LoginRateLimiter;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import com.example.ucs067.studentmanagement.service.ActivityLogService;
import com.example.ucs067.studentmanagement.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Session-based cookie authentication & current profile")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final LoginRateLimiter loginRateLimiter;
    private final UserService userService;
    private final ActivityLogService activityLogService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(
            AuthenticationManager authenticationManager,
            LoginRateLimiter loginRateLimiter,
            UserService userService,
            ActivityLogService activityLogService) {
        this.authenticationManager = authenticationManager;
        this.loginRateLimiter = loginRateLimiter;
        this.userService = userService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Initialize CSRF token cookie")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(CsrfToken token) {
        return ResponseEntity.ok(ApiResponse.ok("CSRF token issued", Map.of("token", token.getToken())));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with username/email and password")
    public ResponseEntity<ApiResponse<UserProfileDto>> login(
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest request,
            HttpServletResponse response) {

        String rateKey = request.getRemoteAddr() + ":" + req.username().trim().toLowerCase();
        if (loginRateLimiter.isBlocked(rateKey)) {
            throw new TooManyRequestsException("Too many failed login attempts. Please try again in 5 minutes.");
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.username().trim(), req.password()));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            loginRateLimiter.reset(rateKey);

            CampusFlowUserDetails details = (CampusFlowUserDetails) auth.getPrincipal();
            UserProfileDto profile = toProfileDto(details);

            activityLogService.logAs(
                    details.getUsername(),
                    details.getRoleNames().stream().findFirst().orElse("USER"),
                    "LOGIN_SUCCESS",
                    "Auth",
                    details.getUserId(),
                    "User signed in via CampusFlow web portal");

            return ResponseEntity.ok(ApiResponse.ok("Signed in successfully", profile));
        } catch (BadCredentialsException ex) {
            loginRateLimiter.recordFailure(rateKey);
            throw new BadCredentialsException("Invalid username or password");
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "Invalidate current session and sign out")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        String username = SecurityUtils.getCurrentUsername();
        String role = SecurityUtils.getCurrentPrimaryRole();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        if (!"anonymousUser".equals(username) && !"system".equals(username)) {
            activityLogService.logAs(username, role, "LOGOUT", "Auth", null, "User signed out");
        }
        return ResponseEntity.ok(ApiResponse.ok("Signed out successfully", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile")
    public ResponseEntity<ApiResponse<UserProfileDto>> me() {
        CampusFlowUserDetails details = SecurityUtils.getCurrentUser()
                .orElseThrow(() -> new BadCredentialsException("Not authenticated"));
        return ResponseEntity.ok(ApiResponse.ok(toProfileDto(details)));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for currently authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        userService.changeOwnPassword(SecurityUtils.getCurrentUserId(), req);
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully", null));
    }

    private UserProfileDto toProfileDto(CampusFlowUserDetails details) {
        if (details.getUserId() != null) {
            return userService.getById(details.getUserId());
        }
        return new UserProfileDto(
                null,
                details.getUsername(),
                details.getEmail(),
                details.getFullName(),
                details.isEnabled(),
                details.getRoleNames(),
                details.getStudentId(),
                details.getFacultyId(),
                null
        );
    }
}
