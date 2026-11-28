package com.example.ucs067.studentmanagement.service;

import com.example.ucs067.studentmanagement.entity.ActivityLog;
import com.example.ucs067.studentmanagement.repository.ActivityLogRepository;
import com.example.ucs067.studentmanagement.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void log(String action, String entityType, Object entityId, String description) {
        logAs(SecurityUtils.getCurrentUsername(), SecurityUtils.getCurrentPrimaryRole(),
                action, entityType, entityId, description);
    }

    @Transactional
    public void logAs(String actorUsername, String actorRole,
                      String action, String entityType, Object entityId, String description) {
        ActivityLog log = new ActivityLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId != null ? String.valueOf(entityId) : null);
        log.setActorUsername(StringUtils.hasText(actorUsername) ? actorUsername : "system");
        log.setActorRole(actorRole);
        log.setDescription(description);
        activityLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<ActivityLog> search(String search, String entityType, String action, Pageable pageable) {
        Specification<ActivityLog> spec = Specification.where((root, query, cb) -> cb.conjunction());
        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("description")), like),
                    cb.like(cb.lower(root.get("actorUsername")), like),
                    cb.like(cb.lower(root.get("entityType")), like)
            ));
        }
        if (StringUtils.hasText(entityType)) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("entityType"), entityType.trim()));
        }
        if (StringUtils.hasText(action)) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), action.trim()));
        }
        return activityLogRepository.findAll(spec, pageable);
    }
}
