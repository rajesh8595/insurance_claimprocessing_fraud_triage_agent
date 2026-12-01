package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Structured output of the document extraction agent. */
public record ExtractedClaimData(
        String claimantName,
        String policyNumber,
        String claimType,
        LocalDate incidentDate,
        String incidentDescription,
        BigDecimal claimedAmount,
        String currency,
        List<BillItem> bills,
        List<String> damageObservations,
        List<String> extractionWarnings) {

    public List<BillItem> billsOrEmpty() {
        return bills == null ? List.of() : bills;
    }

    public List<String> warningsOrEmpty() {
        return extractionWarnings == null ? List.of() : extractionWarnings;
    }
}
