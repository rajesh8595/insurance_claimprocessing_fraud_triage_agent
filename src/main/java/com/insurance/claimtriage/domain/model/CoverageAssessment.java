package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;
import java.util.List;

/** Structured output of the policy coverage agent. */
public record CoverageAssessment(
        boolean covered,
        BigDecimal coveredAmount,
        List<String> applicableClauses,
        List<String> exclusionsTriggered,
        String reasoning) {

    public List<String> exclusionsOrEmpty() {
        return exclusionsTriggered == null ? List.of() : exclusionsTriggered;
    }
}
