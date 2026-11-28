package com.example.ucs067.studentmanagement.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record ReportsDto(
        long totalStudents,
        long totalEnrollments,
        Double averageAttendance,
        Double passPercentage,
        BigDecimal totalFeesBilled,
        BigDecimal totalFeesCollected,
        BigDecimal totalOutstandingFees,
        List<DashboardDto.NameValueMetric> departmentDistribution,
        List<DashboardDto.CourseEnrollmentPoint> courseEnrollmentReport,
        List<CourseAttendanceReport> courseAttendanceReport,
        List<CoursePerformanceReport> coursePerformanceReport,
        List<FacultyWorkloadReport> facultyWorkloadReport,
        List<DashboardDto.FeeChartPoint> feeCollectionReport
) {
    public record CourseAttendanceReport(
            String courseCode,
            String courseName,
            long totalRecords,
            double attendancePercentage
    ) {
    }

    public record CoursePerformanceReport(
            String courseCode,
            String courseName,
            long gradedStudents,
            double averagePercentage,
            double highestMarks,
            double passPercentage
    ) {
    }

    public record FacultyWorkloadReport(
            String employeeCode,
            String facultyName,
            String departmentName,
            long coursesAssigned,
            long weeklyHours
    ) {
    }
}
