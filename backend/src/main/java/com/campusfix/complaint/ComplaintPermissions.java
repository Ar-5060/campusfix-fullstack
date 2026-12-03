package com.campusfix.complaint;

import com.campusfix.common.security.CurrentUser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static com.campusfix.complaint.ComplaintStatus.ASSIGNED;
import static com.campusfix.complaint.ComplaintStatus.IN_PROGRESS;
import static com.campusfix.complaint.ComplaintStatus.OPEN;
import static com.campusfix.complaint.ComplaintStatus.RESOLVED;

/**
 * WHO may do WHAT on a complaint. Used both to enforce rules (service)
 * and to tell the frontend which buttons to show (allowedActions).
 */
@Component
public class ComplaintPermissions {

    public boolean canView(Complaint c, CurrentUser u) {
        return switch (u.role()) {
            case ADMIN -> true;
            case STAFF -> c.isAssignedTo(u.id());
            case STUDENT -> c.isCreatedBy(u.id());
        };
    }

    public boolean can(ComplaintAction action, Complaint c, CurrentUser u) {
        boolean admin = u.isAdmin();
        boolean owner = c.isCreatedBy(u.id());
        boolean assignee = c.isAssignedTo(u.id());
        ComplaintStatus s = c.getStatus();

        return switch (action) {
            case EDIT, CANCEL -> owner && s == OPEN;
            case ASSIGN -> admin && s == OPEN;
            case REASSIGN -> admin && (s == ASSIGNED || s == IN_PROGRESS);
            case START -> (admin || assignee) && s == ASSIGNED;
            case RESOLVE -> (admin || assignee) && s == IN_PROGRESS;
            case CLOSE, REOPEN -> (admin || owner) && s == RESOLVED;
            case REJECT -> admin && (s == OPEN || s == ASSIGNED);
        };
    }

    public List<ComplaintAction> allowedActions(Complaint c, CurrentUser u) {
        List<ComplaintAction> result = new ArrayList<>();
        for (ComplaintAction action : ComplaintAction.values()) {
            if (can(action, c, u)) {
                result.add(action);
            }
        }
        return result;
    }

    /**
     * Which action does "change status from X to Y" mean for this user?
     * Returns null if the transition is not a status-endpoint action (e.g. -> ASSIGNED).
     */
    public ComplaintAction actionFor(ComplaintStatus from, ComplaintStatus to, Complaint c, CurrentUser u) {
        return switch (to) {
            case IN_PROGRESS -> from == RESOLVED ? ComplaintAction.REOPEN : ComplaintAction.START;
            case RESOLVED -> ComplaintAction.RESOLVE;
            case CLOSED -> ComplaintAction.CLOSE;
            case REJECTED -> (from == OPEN && c.isCreatedBy(u.id()) && !u.isAdmin())
                    ? ComplaintAction.CANCEL : ComplaintAction.REJECT;
            case OPEN, ASSIGNED -> null;
        };
    }
}
