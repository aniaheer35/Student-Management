package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.ExamType;

public record ExaminationDto(
        Integer id,
        String name,
        ExamType examType,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        Integer semester,
        String academicYear,
        LocalDate examDate,
        BigDecimal maxMarks,
        BigDecimal passingMarks,
        BigDecimal weightage,
        boolean resultsPublished,
        long gradedCount
) {
}
