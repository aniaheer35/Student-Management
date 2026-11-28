package com.example.ucs067.studentmanagement.repository;

import java.util.List;

import com.example.ucs067.studentmanagement.entity.Announcement;
import com.example.ucs067.studentmanagement.enums.AnnouncementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AnnouncementRepository extends JpaRepository<Announcement, Integer> {

    @Query("SELECT a FROM Announcement a LEFT JOIN FETCH a.department LEFT JOIN FETCH a.createdBy ORDER BY a.createdAt DESC")
    List<Announcement> findAllWithDetails();

    @Query("SELECT a FROM Announcement a LEFT JOIN FETCH a.department LEFT JOIN FETCH a.createdBy WHERE a.status = :status ORDER BY a.publishDate DESC, a.createdAt DESC")
    List<Announcement> findByStatusWithDetails(AnnouncementStatus status);
}
