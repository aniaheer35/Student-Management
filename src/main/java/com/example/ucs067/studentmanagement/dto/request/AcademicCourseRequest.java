package com.example.ucs067.studentmanagement.dto.request;

import com.example.ucs067.studentmanagement.enums.RecordStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AcademicCourseRequest(
        @NotBlank(message = "Course code is required") String courseCode,
        @NotBlank(message = "Course name is required") String courseName,
        String description,
        @NotNull(message = "Department is required") Integer departmentId,
        Integer facultyId,
        @NotNull(message = "Credits are required")
        @Min(value = 1, message = "Credits must be at least 1")
        @Max(value = 10, message = "Credits cannot exceed 10") Integer credits,
        @NotNull(message = "Semester is required")
        @Min(1) @Max(12) Integer semester,
        @NotBlank(message = "Academic year is required") String academicYear,
        @NotNull(message = "Maximum capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1") Integer maxCapacity,
        RecordStatus status
) {
}
