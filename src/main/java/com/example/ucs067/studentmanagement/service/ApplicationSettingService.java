package com.example.ucs067.studentmanagement.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.ucs067.studentmanagement.entity.ApplicationSetting;
import com.example.ucs067.studentmanagement.repository.ApplicationSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationSettingService {

    private final ApplicationSettingRepository settingRepository;
    private final ActivityLogService activityLogService;

    public ApplicationSettingService(
            ApplicationSettingRepository settingRepository,
            ActivityLogService activityLogService) {
        this.settingRepository = settingRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<ApplicationSetting> getAll() {
        return settingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Map<String, String> getAsMap() {
        Map<String, String> map = new LinkedHashMap<>();
        settingRepository.findAll().forEach(s -> map.put(s.getSettingKey(), s.getSettingValue()));
        return map;
    }

    @Transactional(readOnly = true)
    public String getValue(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(ApplicationSetting::getSettingValue)
                .orElse(defaultValue);
    }

    @Transactional(readOnly = true)
    public double getAttendanceThreshold() {
        try {
            return Double.parseDouble(getValue("attendance.min_threshold", "75"));
        } catch (NumberFormatException ex) {
            return 75.0;
        }
    }

    @Transactional(readOnly = true)
    public BigDecimal getDefaultPassPercentage() {
        try {
            return new BigDecimal(getValue("grading.pass_percentage", "40"));
        } catch (NumberFormatException ex) {
            return new BigDecimal("40");
        }
    }

    @Transactional(readOnly = true)
    public String getCurrentAcademicYear() {
        return getValue("academic.current_year", "2026-27");
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> updates) {
        updates.forEach((key, value) -> {
            if (key != null && value != null) {
                ApplicationSetting setting = settingRepository.findBySettingKey(key)
                        .orElseGet(() -> {
                            ApplicationSetting created = new ApplicationSetting();
                            created.setSettingKey(key);
                            return created;
                        });
                setting.setSettingValue(value.trim());
                settingRepository.save(setting);
            }
        });
        activityLogService.log("SETTINGS_UPDATED", "ApplicationSetting", "global",
                "Updated application settings: " + String.join(", ", updates.keySet()));
        return getAsMap();
    }
}
