package com.insurance.claimtriage.agent.adjudication;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The auto-approve decision is plain, auditable code - the model never makes it.
 * A claim is auto-approved only when every check passes; any failed check routes it to an adjuster.
 */
@Component
public class AdjudicationPolicy {

    private final BigDecimal autoApproveMaxAmount;
    private final int fraudThreshold;

    public AdjudicationPolicy(ClaimsProperties properties) {
        this.autoApproveMaxAmount = properties.adjudication().autoApproveMaxAmount();
        this.fraudThreshold = properties.adjudication().fraudThreshold();
    }

    /** @return the reasons this claim needs a human; empty means it can be auto-approved */
    public List<String> routingReasons(ExtractedClaimData claim, CoverageAssessment coverage, FraudAssessment fraud) {
        List<String> reasons = new ArrayList<>();
        if (claim.claimedAmount() == null) {
            reasons.add("Claimed amount could not be read from the documents");
        } else if (claim.claimedAmount().compareTo(autoApproveMaxAmount) > 0) {
            reasons.add("Claimed amount " + claim.claimedAmount() + " is above the auto-approve limit "
                    + autoApproveMaxAmount);
        }
        if (!claim.warningsOrEmpty().isEmpty()) {
            reasons.add("Document extraction warnings: " + String.join("; ", claim.warningsOrEmpty()));
        }
        if (!coverage.covered()) {
            reasons.add("Not covered by the policy wording");
        }
        if (!coverage.exclusionsOrEmpty().isEmpty()) {
            reasons.add("Policy exclusions triggered: " + String.join("; ", coverage.exclusionsOrEmpty()));
        }
        if (coverage.covered() && coverage.coveredAmount() == null) {
            reasons.add("Covered amount could not be determined");
        }
        if (fraud.score() >= fraudThreshold) {
            reasons.add("Fraud score " + fraud.score() + " is at or above the threshold " + fraudThreshold);
        }
        return reasons;
    }

    /** Amount payable on auto-approval: never more than was claimed or than the policy covers. */
    public BigDecimal payableAmount(ExtractedClaimData claim, CoverageAssessment coverage) {
        return claim.claimedAmount().min(coverage.coveredAmount());
    }
}
