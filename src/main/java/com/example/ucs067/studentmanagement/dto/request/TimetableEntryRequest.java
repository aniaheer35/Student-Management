package com.example.ucs067.studentmanagement.dto.request;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TimetableEntryRequest(
        @NotNull(message = "Course is required") Integer academicCourseId,
        Integer facultyId,
        @NotNull(message = "Department is required") Integer departmentId,
        @NotNull(message = "Semester is required") @Min(1) @Max(12) Integer semester,
        @NotBlank(message = "Academic term is required") String academicTerm,
        @NotNull(message = "Day of week is required") DayOfWeek dayOfWeek,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @NotBlank(message = "Classroom is required") String classroom
) {
}
