package com.insurance.claimtriage.workflow;

import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.domain.model.AdjusterDecision;
import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface ClaimProcessingWorkflow {

    @WorkflowMethod
    AdjudicationResult process(String claimId);

    /** Sent when a human adjuster finishes reviewing a routed claim. */
    @SignalMethod
    void adjusterDecision(AdjusterDecision decision);

    @QueryMethod
    String currentStage();
}
