package com.campusfix.complaint;

import java.util.Map;
import java.util.Set;

/**
 * The complaint lifecycle in ONE place (see docs/02-srs.md, section 5).
 *
 * OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
 *   \-> REJECTED   \-> REJECTED       \-> IN_PROGRESS (reopen)
 */
public enum ComplaintStatus {
    OPEN,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    REJECTED;

    private static final Map<ComplaintStatus, Set<ComplaintStatus>> ALLOWED = Map.of(
            OPEN, Set.of(ASSIGNED, REJECTED),
            ASSIGNED, Set.of(IN_PROGRESS, REJECTED),
            IN_PROGRESS, Set.of(RESOLVED),
            RESOLVED, Set.of(CLOSED, IN_PROGRESS),
            CLOSED, Set.of(),
            REJECTED, Set.of()
    );

    public boolean canTransitionTo(ComplaintStatus target) {
        return ALLOWED.get(this).contains(target);
    }

    public boolean isTerminal() {
        return ALLOWED.get(this).isEmpty();
    }
}
