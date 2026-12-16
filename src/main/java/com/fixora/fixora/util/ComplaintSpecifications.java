package com.fixora.fixora.util;

import com.fixora.fixora.entity.Complaint;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ComplaintSpecifications {

    private ComplaintSpecifications() {
    }

    public static Specification<Complaint> filter(
            String search,
            Long categoryId,
            Long departmentId,
            Long citizenId,
            Long assignedOfficerId,
            ComplaintPriority priority,
            ComplaintStatus status,
            Boolean isPublic
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("complaintNumber")), pattern),
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("area")), pattern),
                        cb.like(cb.lower(root.get("locationAddress")), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (citizenId != null) {
                predicates.add(cb.equal(root.get("citizen").get("id"), citizenId));
            }
            if (assignedOfficerId != null) {
                predicates.add(cb.equal(root.get("assignedOfficer").get("id"), assignedOfficerId));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (isPublic != null) {
                predicates.add(cb.equal(root.get("isPublic"), isPublic));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
