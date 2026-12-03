package com.campusfix.complaint;

/**
 * Buttons the frontend may show. The backend sends the allowed ones in
 * ComplaintResponse.allowedActions, so the UI never re-implements the rules.
 */
public enum ComplaintAction {
    EDIT,      // owner student, while OPEN
    CANCEL,    // owner student, OPEN -> REJECTED
    ASSIGN,    // admin, OPEN -> ASSIGNED
    REASSIGN,  // admin, ASSIGNED / IN_PROGRESS, new staff
    START,     // assignee or admin, ASSIGNED -> IN_PROGRESS
    RESOLVE,   // assignee or admin, IN_PROGRESS -> RESOLVED
    CLOSE,     // owner or admin, RESOLVED -> CLOSED
    REOPEN,    // owner or admin, RESOLVED -> IN_PROGRESS
    REJECT     // admin, OPEN / ASSIGNED -> REJECTED
}
