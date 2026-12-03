package com.campusfix.dashboard;

import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.Complaint;
import com.campusfix.complaint.ComplaintMapper;
import com.campusfix.complaint.ComplaintRepository;
import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;
import com.campusfix.dashboard.dto.DashboardSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

import static com.campusfix.complaint.ComplaintSpecifications.hasPriority;
import static com.campusfix.complaint.ComplaintSpecifications.hasStatus;
import static com.campusfix.complaint.ComplaintSpecifications.visibleTo;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintMapper complaintMapper;

    public DashboardSummary summary(CurrentUser user) {
        Specification<Complaint> scope = visibleTo(user);

        Map<ComplaintStatus, Long> byStatus = new EnumMap<>(ComplaintStatus.class);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s, complaintRepository.count(scope.and(hasStatus(s))));
        }
        Map<Priority, Long> byPriority = new EnumMap<>(Priority.class);
        for (Priority p : Priority.values()) {
            byPriority.put(p, complaintRepository.count(scope.and(hasPriority(p))));
        }
        var recent = complaintRepository
                .findAll(scope, PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "updatedAt")))
                .map(complaintMapper::toListItem)
                .getContent();

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new DashboardSummary(total, byStatus, byPriority, recent);
    }
}
