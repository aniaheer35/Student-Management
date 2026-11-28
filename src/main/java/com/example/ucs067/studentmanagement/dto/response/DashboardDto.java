package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.util.List;

import com.example.ucs067.studentmanagement.entity.ActivityLog;

public record DashboardDto(
        String role,
        String academicYear,
        Kpis kpis,
        List<NameValueMetric> monthlyEnrollmentTrend,
        List<NameValueMetric> studentsByDepartment,
        List<AttendanceTrendPoint> attendanceOverview,
        List<NameValueMetric> gradeDistribution,
        List<FeeChartPoint> feeCollectionOverview,
        List<CourseEnrollmentPoint> courseEnrollmentDistribution,
        List<StudentDto> recentStudents,
        List<ExaminationDto> upcomingExaminations,
        List<AnnouncementDto> recentAnnouncements,
        List<TimetableEntryDto> upcomingClasses,
        List<ActivityLog> recentActivity,
        List<StudentAttendanceSummaryDto> lowAttendanceStudents
) {
    public record Kpis(
            long totalStudents,
            long activeStudents,
            long totalFaculty,
            long activeCourses,
            Double averageAttendance,
            BigDecimal pendingFees
    ) {
    }

    public record NameValueMetric(
            String name,
            long value
    ) {
    }

    public record AttendanceTrendPoint(
            String label,
            long present,
            long absent,
            long late,
            long excused,
            double percentage
    ) {
    }

    public record FeeChartPoint(
            String category,
            BigDecimal collected,
            BigDecimal pending
    ) {
    }

    public record CourseEnrollmentPoint(
            String courseCode,
            String courseName,
            long enrolled,
            int capacity
    ) {
    }
}
