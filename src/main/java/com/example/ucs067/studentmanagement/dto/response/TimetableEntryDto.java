package com.example.ucs067.studentmanagement.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableEntryDto(
        Integer id,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        Integer facultyId,
        String facultyName,
        Integer departmentId,
        String departmentCode,
        String departmentName,
        Integer semester,
        String academicTerm,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        String classroom
) {
}
