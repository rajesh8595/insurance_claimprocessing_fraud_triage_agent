package com.insurance.claimtriage.messaging;

import com.insurance.claimtriage.workflow.ClaimWorkflowGateway;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Bridges Kafka to Temporal: each submitted claim starts one durable workflow. */
@Component
public class ClaimSubmittedListener {

    private final ClaimWorkflowGateway workflows;

    public ClaimSubmittedListener(ClaimWorkflowGateway workflows) {
        this.workflows = workflows;
    }

    @KafkaListener(topics = Topics.CLAIM_SUBMITTED)
    public void onClaimSubmitted(ClaimEvent event) {
        workflows.start(event.claimId());
    }
}
