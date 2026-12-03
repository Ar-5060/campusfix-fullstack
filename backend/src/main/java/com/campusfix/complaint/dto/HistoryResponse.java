package com.campusfix.complaint.dto;

import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.history.HistoryAction;
import com.campusfix.user.dto.UserSummary;

import java.time.Instant;

public record HistoryResponse(
        Long id,
        HistoryAction action,
        ComplaintStatus fromStatus,
        ComplaintStatus toStatus,
        UserSummary changedBy,
        UserSummary assignee,
        String note,
        Instant changedAt
) {}
