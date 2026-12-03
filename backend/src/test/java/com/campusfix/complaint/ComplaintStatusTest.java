package com.campusfix.complaint;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure unit test of the lifecycle table (docs/02-srs.md, section 5.2). */
class ComplaintStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed = {2}")
    @CsvSource({
            "OPEN, ASSIGNED, true",
            "OPEN, REJECTED, true",
            "OPEN, IN_PROGRESS, false",
            "OPEN, RESOLVED, false",
            "ASSIGNED, IN_PROGRESS, true",
            "ASSIGNED, REJECTED, true",
            "ASSIGNED, RESOLVED, false",
            "IN_PROGRESS, RESOLVED, true",
            "IN_PROGRESS, CLOSED, false",
            "IN_PROGRESS, REJECTED, false",
            "RESOLVED, CLOSED, true",
            "RESOLVED, IN_PROGRESS, true",
            "RESOLVED, OPEN, false",
            "CLOSED, OPEN, false",
            "CLOSED, IN_PROGRESS, false",
            "REJECTED, OPEN, false"
    })
    void transitions(ComplaintStatus from, ComplaintStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @CsvSource({"CLOSED, true", "REJECTED, true", "OPEN, false", "RESOLVED, false"})
    void terminalStates(ComplaintStatus status, boolean terminal) {
        assertThat(status.isTerminal()).isEqualTo(terminal);
    }
}
