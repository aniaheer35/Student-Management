package com.example.ucs067.studentmanagement.dto.request;

import com.example.ucs067.studentmanagement.enums.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRequest(
        @NotBlank(message = "Email is required") @Email(message = "Valid email is required") String email,
        @NotBlank(message = "Full name is required") String fullName,
        @NotNull(message = "Role is required") RoleName role,
        Boolean active,
        Integer studentId,
        Integer facultyId
) {
}
