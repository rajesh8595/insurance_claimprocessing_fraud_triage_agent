package com.insurance.claimtriage.workflow;

import com.insurance.claimtriage.agent.adjudication.AdjudicationAgent;
import com.insurance.claimtriage.agent.coverage.PolicyCoverageAgent;
import com.insurance.claimtriage.agent.extraction.DocumentExtractionAgent;
import com.insurance.claimtriage.agent.fraud.FraudScoringAgent;
import com.insurance.claimtriage.domain.ClaimStatus;
import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.Decision;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import com.insurance.claimtriage.messaging.ClaimEvent;
import com.insurance.claimtriage.messaging.ClaimEventPublisher;
import com.insurance.claimtriage.messaging.Topics;
import com.insurance.claimtriage.observability.AgentObservations;
import com.insurance.claimtriage.service.ClaimService;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Thin adapter: maps each workflow step onto an agent call plus claim state and events. */
@Component
public class ClaimActivitiesImpl implements ClaimActivities {

    private final ClaimService claims;
    private final DocumentExtractionAgent extractionAgent;
    private final PolicyCoverageAgent coverageAgent;
    private final FraudScoringAgent fraudAgent;
    private final AdjudicationAgent adjudicationAgent;
    private final ClaimEventPublisher events;
    private final AgentObservations observations;

    public ClaimActivitiesImpl(ClaimService claims, DocumentExtractionAgent extractionAgent,
                               PolicyCoverageAgent coverageAgent, FraudScoringAgent fraudAgent,
                               AdjudicationAgent adjudicationAgent, ClaimEventPublisher events,
                               AgentObservations observations) {
        this.claims = claims;
        this.extractionAgent = extractionAgent;
        this.coverageAgent = coverageAgent;
        this.fraudAgent = fraudAgent;
        this.adjudicationAgent = adjudicationAgent;
        this.events = events;
        this.observations = observations;
    }

    @Override
    public ExtractedClaimData extractDocuments(String claimId) {
        UUID id = UUID.fromString(claimId);
        claims.moveTo(id, ClaimStatus.EXTRACTING);
        ExtractedClaimData data = observations.observe("extraction", claimId,
                () -> extractionAgent.extract(claims.documents(id)));
        claims.moveTo(id, ClaimStatus.ASSESSING);
        return data;
    }

    @Override
    public CoverageAssessment assessCoverage(String claimId, ExtractedClaimData claim) {
        // Use the policy number the claim was filed under, not whatever the documents say.
        String policyNumber = claims.get(UUID.fromString(claimId)).getPolicyNumber();
        return observations.observe("coverage", claimId, () -> coverageAgent.assess(policyNumber, claim));
    }

    @Override
    public FraudAssessment scoreFraud(String claimId, ExtractedClaimData claim) {
        return observations.observe("fraud", claimId,
                () -> fraudAgent.score(UUID.fromString(claimId), claim));
    }

    @Override
    public AdjudicationResult adjudicate(String claimId, ExtractedClaimData claim, CoverageAssessment coverage,
                                         FraudAssessment fraud) {
        claims.recordAssessment(UUID.fromString(claimId), claim.claimedAmount(), fraud.score());
        return observations.observe("adjudication", claimId,
                () -> adjudicationAgent.adjudicate(claim, coverage, fraud));
    }

    @Override
    public void requestAdjusterReview(String claimId, AdjudicationResult result) {
        UUID id = UUID.fromString(claimId);
        claims.recordDecision(id, result, ClaimStatus.PENDING_ADJUSTER);
        events.publish(Topics.CLAIM_REVIEW_REQUIRED,
                ClaimEvent.of(id, ClaimStatus.PENDING_ADJUSTER.name(), result.summary()));
    }

    @Override
    public void escalateReview(String claimId) {
        events.publish(Topics.CLAIM_REVIEW_REQUIRED,
                ClaimEvent.of(UUID.fromString(claimId), "REVIEW_OVERDUE", "Adjuster review SLA exceeded"));
    }

    @Override
    public void recordOutcome(String claimId, AdjudicationResult result) {
        UUID id = UUID.fromString(claimId);
        ClaimStatus status = result.decision() == Decision.REJECTED_BY_ADJUSTER
                ? ClaimStatus.REJECTED
                : ClaimStatus.APPROVED;
        claims.recordDecision(id, result, status);
        events.publish(Topics.CLAIM_DECIDED, ClaimEvent.of(id, status.name(), result.decision().name()));
    }
}
