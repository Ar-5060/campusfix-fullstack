package com.campusfix.complaint.history;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintHistoryRepository extends JpaRepository<ComplaintHistory, Long> {

    @EntityGraph(attributePaths = {"changedBy", "assignee"})
    List<ComplaintHistory> findByComplaintIdOrderByChangedAtAscIdAsc(Long complaintId);
}
