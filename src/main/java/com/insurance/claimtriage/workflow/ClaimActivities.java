package com.insurance.claimtriage.workflow;

import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import io.temporal.activity.ActivityInterface;

/** Every side effect of the workflow. Each method may be retried, so each must be idempotent. */
@ActivityInterface
public interface ClaimActivities {

    ExtractedClaimData extractDocuments(String claimId);

    CoverageAssessment assessCoverage(String claimId, ExtractedClaimData claim);

    FraudAssessment scoreFraud(String claimId, ExtractedClaimData claim);

    AdjudicationResult adjudicate(String claimId, ExtractedClaimData claim, CoverageAssessment coverage,
                                  FraudAssessment fraud);

    void requestAdjusterReview(String claimId, AdjudicationResult result);

    void escalateReview(String claimId);

    void recordOutcome(String claimId, AdjudicationResult result);
}
