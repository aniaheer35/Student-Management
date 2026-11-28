package com.example.ucs067.studentmanagement.repository;

import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.ApplicationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationSettingRepository extends JpaRepository<ApplicationSetting, Integer> {
    Optional<ApplicationSetting> findBySettingKey(String settingKey);
}
