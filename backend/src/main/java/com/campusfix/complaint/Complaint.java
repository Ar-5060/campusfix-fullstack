package com.campusfix.complaint;

import com.campusfix.category.Category;
import com.campusfix.common.entity.BaseEntity;
import com.campusfix.department.Department;
import com.campusfix.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * One reported problem. Note the TWO links to User: createdBy (the student) and assignedTo (the staff).
 * History is NOT a @OneToMany here on purpose; it is read through ComplaintHistoryRepository.
 */
@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaints_status", columnList = "status"),
        @Index(name = "idx_complaints_created_by", columnList = "created_by"),
        @Index(name = "idx_complaints_assigned_to", columnList = "assigned_to"),
        @Index(name = "idx_complaints_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class Complaint extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** CF-2026-00042. Filled right after the first save, from the generated id. */
    @Column(name = "ticket_no", unique = true, length = 20)
    private String ticketNo;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 120)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public boolean isCreatedBy(Long userId) {
        return createdBy != null && createdBy.getId().equals(userId);
    }

    public boolean isAssignedTo(Long userId) {
        return assignedTo != null && assignedTo.getId().equals(userId);
    }
}
