package com.campusfix.complaint;

import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.dto.ComplaintFilter;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/**
 * Small reusable WHERE clauses. The service combines only the filters that were sent,
 * so we don't need one repository method per combination.
 */
public final class ComplaintSpecifications {

    private ComplaintSpecifications() {
    }

    /** What this user is allowed to see: student = own, staff = assigned to them, admin = all. */
    public static Specification<Complaint> visibleTo(CurrentUser user) {
        return (root, query, cb) -> switch (user.role()) {
            case ADMIN -> cb.conjunction();
            case STAFF -> cb.equal(root.get("assignedTo").get("id"), user.id());
            case STUDENT -> cb.equal(root.get("createdBy").get("id"), user.id());
        };
    }

    public static Specification<Complaint> matches(ComplaintFilter f, CurrentUser user) {
        Specification<Complaint> spec = visibleTo(user);
        if (f.status() != null && !f.status().isEmpty()) {
            spec = spec.and((root, q, cb) -> root.get("status").in(f.status()));
        }
        if (f.priority() != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("priority"), f.priority()));
        }
        if (f.categoryId() != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("category").get("id"), f.categoryId()));
        }
        if (f.departmentId() != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("department").get("id"), f.departmentId()));
        }
        if (f.assignedToId() != null && user.isAdmin()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("assignedTo").get("id"), f.assignedToId()));
        }
        if (f.q() != null && !f.q().isBlank()) {
            String like = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.get("description")), like),
                    cb.like(cb.lower(root.get("ticketNo")), like)));
        }
        return spec;
    }

    public static Specification<Complaint> hasStatus(ComplaintStatus status) {
        return (root, q, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Complaint> hasPriority(Priority priority) {
        return (root, q, cb) -> cb.equal(root.get("priority"), priority);
    }
}
