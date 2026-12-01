package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param routingReasons why the claim could not be auto-approved; empty when it was
 * @param summary        reasoned summary written for the adjuster / audit trail
 */
public record AdjudicationResult(Decision decision, BigDecimal approvedAmount, List<String> routingReasons,
                                 String summary) {
}
