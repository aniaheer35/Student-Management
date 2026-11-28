package com.example.ucs067.studentmanagement.repository;

import java.time.DayOfWeek;
import java.util.List;

import com.example.ucs067.studentmanagement.entity.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Integer> {

    @Query("SELECT t FROM TimetableEntry t JOIN FETCH t.academicCourse ac JOIN FETCH t.department LEFT JOIN FETCH t.faculty ORDER BY t.dayOfWeek, t.startTime")
    List<TimetableEntry> findAllWithDetails();

    List<TimetableEntry> findByDayOfWeekAndAcademicTerm(DayOfWeek dayOfWeek, String academicTerm);

    @Query("SELECT t FROM TimetableEntry t JOIN FETCH t.academicCourse ac JOIN FETCH t.department LEFT JOIN FETCH t.faculty WHERE t.academicCourse.id IN :courseIds ORDER BY t.dayOfWeek, t.startTime")
    List<TimetableEntry> findByCourseIdsWithDetails(List<Integer> courseIds);
}
