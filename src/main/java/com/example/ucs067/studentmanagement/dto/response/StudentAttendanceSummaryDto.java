package com.example.ucs067.studentmanagement.dto.response;

public record StudentAttendanceSummaryDto(
        Integer studentId,
        String studentName,
        String rollNumber,
        long totalSessions,
        long presentCount,
        long lateCount,
        long excusedCount,
        long absentCount,
        double attendancePercentage,
        boolean belowThreshold
) {
}
