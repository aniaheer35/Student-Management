package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.ucs067.studentmanagement.enums.ExamType;

public record GradeDto(
        Integer id,
        Integer examinationId,
        String examinationName,
        ExamType examType,
        LocalDate examDate,
        Integer academicCourseId,
        String courseCode,
        String courseName,
        Integer semester,
        String academicYear,
        Integer studentId,
        String studentName,
        String studentRollNumber,
        BigDecimal marksObtained,
        BigDecimal maxMarks,
        BigDecimal passingMarks,
        BigDecimal percentage,
        String letterGrade,
        boolean passed,
        boolean resultsPublished,
        String remarks
) {
}
