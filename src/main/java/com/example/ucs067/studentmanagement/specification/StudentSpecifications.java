package com.example.ucs067.studentmanagement.specification;

import com.example.ucs067.studentmanagement.Student;
import com.example.ucs067.studentmanagement.enums.EnrollmentStatus;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class StudentSpecifications {

    private StudentSpecifications() {
    }

    public static Specification<Student> filter(
            String search,
            Integer departmentId,
            Integer semester,
            EnrollmentStatus status,
            String academicYear,
            boolean includeArchived) {

        Specification<Student> spec = Specification.where((root, query, cb) -> cb.conjunction());

        if (StringUtils.hasText(search)) {
            String like = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("rollNumber"), "")), like)
            ));
        }

        if (departmentId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("department", JoinType.LEFT).get("id"), departmentId));
        }

        if (semester != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("semester"), semester));
        }

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("enrollmentStatus"), status));
        } else if (!includeArchived) {
            spec = spec.and((root, query, cb) ->
                    cb.notEqual(root.get("enrollmentStatus"), EnrollmentStatus.ARCHIVED));
        }

        if (StringUtils.hasText(academicYear)) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("academicYear"), academicYear.trim()));
        }

        return spec;
    }
}
