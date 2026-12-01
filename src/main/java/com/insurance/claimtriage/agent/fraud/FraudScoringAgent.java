package com.insurance.claimtriage.agent.fraud;

import com.insurance.claimtriage.agent.fraud.rules.FraudRule;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import com.insurance.claimtriage.domain.model.FraudSignal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Agent 3 - combines deterministic rules (duplicate bills, inflated amounts, mismatched totals)
 * with a model review that looks for inconsistencies rules cannot express.
 * The final score is the higher of the two, so the model can raise suspicion but never lower it.
 */
@Component
public class FraudScoringAgent {

    private final List<FraudRule> rules;
    private final ChatClient chatClient;

    public FraudScoringAgent(List<FraudRule> rules, ChatClient.Builder builder,
                             @Value("classpath:prompts/fraud-system.st") Resource systemPrompt) {
        this.rules = rules;
        this.chatClient = builder.defaultSystem(systemPrompt).build();
    }

    public FraudAssessment score(UUID claimId, ExtractedClaimData claim) {
        List<FraudSignal> ruleSignals = rules.stream()
                .flatMap(rule -> rule.evaluate(claimId, claim).stream())
                .toList();
        int ruleScore = Math.min(100, ruleSignals.stream().mapToInt(FraudSignal::weight).sum());

        String signalText = ruleSignals.isEmpty() ? "none" : ruleSignals.stream()
                .map(signal -> "- " + signal.code() + ": " + signal.description())
                .collect(Collectors.joining("\n"));

        FraudAssessment review = chatClient.prompt()
                .user(user -> user.text("""
                                CLAIM:
                                {claim}

                                SIGNALS ALREADY RAISED BY RULES:
                                {signals}
                                """)
                        .param("claim", claim.toString())
                        .param("signals", signalText))
                .call()
                .entity(FraudAssessment.class);

        List<FraudSignal> all = new ArrayList<>(ruleSignals);
        if (review.signals() != null) {
            all.addAll(review.signals());
        }
        int score = Math.max(ruleScore, Math.clamp(review.score(), 0, 100));
        return new FraudAssessment(score, all, review.reasoning());
    }
}
