package com.insurance.claimtriage.workflow;

import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.domain.model.AdjusterDecision;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.Decision;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Async;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import java.time.Duration;

/**
 * Orchestrates the four agents for one claim. Must stay deterministic:
 * all I/O (LLM calls, database, S3, Kafka) happens in {@link ClaimActivities}.
 */
public class ClaimProcessingWorkflowImpl implements ClaimProcessingWorkflow {

    /** How long a routed claim may wait for an adjuster before it is escalated. */
    private static final Duration REVIEW_SLA = Duration.ofDays(2);

    private final ClaimActivities activities = Workflow.newActivityStub(ClaimActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofMinutes(5))
                    .setRetryOptions(RetryOptions.newBuilder()
                            .setInitialInterval(Duration.ofSeconds(2))
                            .setBackoffCoefficient(2.0)
                            .setMaximumAttempts(5)
                            .build())
                    .build());

    private String stage = "RECEIVED";
    private AdjusterDecision adjusterDecision;

    @Override
    public AdjudicationResult process(String claimId) {
        stage = "EXTRACTION";
        ExtractedClaimData claim = activities.extractDocuments(claimId);

        // Coverage and fraud checks are independent, so they run in parallel.
        stage = "COVERAGE_AND_FRAUD";
        Promise<CoverageAssessment> coverage = Async.function(activities::assessCoverage, claimId, claim);
        Promise<FraudAssessment> fraud = Async.function(activities::scoreFraud, claimId, claim);

        stage = "ADJUDICATION";
        AdjudicationResult result = activities.adjudicate(claimId, claim, coverage.get(), fraud.get());

        if (result.decision() == Decision.ROUTED_TO_ADJUSTER) {
            stage = "AWAITING_ADJUSTER";
            activities.requestAdjusterReview(claimId, result);

            boolean decidedInTime = Workflow.await(REVIEW_SLA, () -> adjusterDecision != null);
            if (!decidedInTime) {
                activities.escalateReview(claimId);
                Workflow.await(() -> adjusterDecision != null);
            }
            result = applyAdjusterDecision(result);
        }

        activities.recordOutcome(claimId, result);
        stage = "COMPLETED";
        return result;
    }

    private AdjudicationResult applyAdjusterDecision(AdjudicationResult routed) {
        Decision decision = adjusterDecision.approved()
                ? Decision.APPROVED_BY_ADJUSTER
                : Decision.REJECTED_BY_ADJUSTER;
        String summary = routed.summary() + "\n\nAdjuster " + adjusterDecision.adjusterId() + ": "
                + adjusterDecision.notes();
        return new AdjudicationResult(decision,
                adjusterDecision.approved() ? adjusterDecision.approvedAmount() : null,
                routed.routingReasons(), summary);
    }

    @Override
    public void adjusterDecision(AdjusterDecision decision) {
        this.adjusterDecision = decision;
    }

    @Override
    public String currentStage() {
        return stage;
    }
}
