package com.insurance.claimtriage.api.dto;

import com.insurance.claimtriage.domain.Claim;
import com.insurance.claimtriage.domain.ClaimStatus;
import com.insurance.claimtriage.domain.model.Decision;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ClaimResponse(UUID claimId, String policyNumber, String claimType, ClaimStatus status,
                            Decision decision, BigDecimal claimedAmount, BigDecimal approvedAmount,
                            Integer fraudScore, String summary, Instant updatedAt) {

    public static ClaimResponse from(Claim claim) {
        return new ClaimResponse(claim.getId(), claim.getPolicyNumber(), claim.getClaimType(), claim.getStatus(),
                claim.getDecision(), claim.getClaimedAmount(), claim.getApprovedAmount(), claim.getFraudScore(),
                claim.getSummary(), claim.getUpdatedAt());
    }
}
