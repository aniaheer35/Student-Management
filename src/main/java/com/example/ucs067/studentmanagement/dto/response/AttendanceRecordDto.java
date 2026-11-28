package com.example.ucs067.studentmanagement.dto.response;

import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.AttendanceStatus;

public record AttendanceRecordDto(
        Integer id,
        Integer sessionId,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        LocalDate sessionDate,
        String topic,
        Integer studentId,
        String studentName,
        String studentRollNumber,
        AttendanceStatus status,
        String remarks
) {
}
