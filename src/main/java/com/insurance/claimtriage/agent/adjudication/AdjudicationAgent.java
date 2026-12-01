package com.insurance.claimtriage.agent.adjudication;

import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.Decision;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Agent 4 - applies {@link AdjudicationPolicy} to decide auto-approve vs. adjuster,
 * then has the model write the reasoned summary that accompanies the decision.
 */
@Component
public class AdjudicationAgent {

    private final AdjudicationPolicy policy;
    private final ChatClient chatClient;

    public AdjudicationAgent(AdjudicationPolicy policy, ChatClient.Builder builder,
                             @Value("classpath:prompts/adjudication-system.st") Resource systemPrompt) {
        this.policy = policy;
        this.chatClient = builder.defaultSystem(systemPrompt).build();
    }

    public AdjudicationResult adjudicate(ExtractedClaimData claim, CoverageAssessment coverage,
                                         FraudAssessment fraud) {
        List<String> reasons = policy.routingReasons(claim, coverage, fraud);
        boolean autoApprove = reasons.isEmpty();
        Decision decision = autoApprove ? Decision.AUTO_APPROVED : Decision.ROUTED_TO_ADJUSTER;

        String summary = chatClient.prompt()
                .user(user -> user.text("""
                                DECISION: {decision}
                                REASONS FOR ROUTING TO AN ADJUSTER: {reasons}

                                CLAIM:
                                {claim}

                                COVERAGE ASSESSMENT:
                                {coverage}

                                FRAUD ASSESSMENT:
                                {fraud}
                                """)
                        .param("decision", decision.name())
                        .param("reasons", autoApprove ? "none" : String.join("; ", reasons))
                        .param("claim", claim.toString())
                        .param("coverage", coverage.toString())
                        .param("fraud", fraud.toString()))
                .call()
                .content();

        return new AdjudicationResult(decision, autoApprove ? policy.payableAmount(claim, coverage) : null,
                reasons, summary);
    }
}
