package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;

/** Signal payload sent to the workflow when a human adjuster finishes a review. */
public record AdjusterDecision(boolean approved, BigDecimal approvedAmount, String adjusterId, String notes) {
}
