package com.example.ucs067.studentmanagement.repository;

import com.example.ucs067.studentmanagement.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ActivityLogRepository
        extends JpaRepository<ActivityLog, Integer>, JpaSpecificationExecutor<ActivityLog> {
}
