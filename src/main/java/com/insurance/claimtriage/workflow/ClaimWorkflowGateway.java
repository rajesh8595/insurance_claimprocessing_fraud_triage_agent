package com.insurance.claimtriage.workflow;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.AdjusterDecision;
import io.temporal.api.enums.v1.WorkflowIdReusePolicy;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowExecutionAlreadyStarted;
import io.temporal.client.WorkflowOptions;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** The only place the rest of the application talks to Temporal. */
@Component
public class ClaimWorkflowGateway {

    private final WorkflowClient client;
    private final String taskQueue;

    public ClaimWorkflowGateway(WorkflowClient client, ClaimsProperties properties) {
        this.client = client;
        this.taskQueue = properties.temporal().taskQueue();
    }

    /** One workflow per claim, ever: a redelivered Kafka message does not reprocess the claim. */
    public void start(UUID claimId) {
        ClaimProcessingWorkflow workflow = client.newWorkflowStub(ClaimProcessingWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(taskQueue)
                        .setWorkflowId(workflowId(claimId))
                        .setWorkflowIdReusePolicy(WorkflowIdReusePolicy.WORKFLOW_ID_REUSE_POLICY_REJECT_DUPLICATE)
                        .build());
        try {
            WorkflowClient.start(workflow::process, claimId.toString());
        } catch (WorkflowExecutionAlreadyStarted alreadyStarted) {
            // Duplicate delivery of claim.submitted - nothing to do.
        }
    }

    public void submitAdjusterDecision(UUID claimId, AdjusterDecision decision) {
        client.newWorkflowStub(ClaimProcessingWorkflow.class, workflowId(claimId)).adjusterDecision(decision);
    }

    private static String workflowId(UUID claimId) {
        return "claim-" + claimId;
    }
}
