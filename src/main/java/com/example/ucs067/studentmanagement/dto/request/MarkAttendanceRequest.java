package com.example.ucs067.studentmanagement.dto.request;

import java.time.LocalDate;
import java.util.List;

import com.example.ucs067.studentmanagement.enums.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record MarkAttendanceRequest(
        @NotNull(message = "Course is required") Integer academicCourseId,
        @NotNull(message = "Session date is required") LocalDate sessionDate,
        String topic,
        @NotEmpty(message = "Attendance entries are required") @Valid List<Entry> entries
) {
    public record Entry(
            @NotNull(message = "Student ID is required") Integer studentId,
            @NotNull(message = "Attendance status is required") AttendanceStatus status,
            String remarks
    ) {
    }
}
