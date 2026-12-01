package com.insurance.claimtriage.agent.coverage;

import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Agent 2 - RAG over the policy wording: retrieves the clauses relevant to this claim
 * and asks the model whether, and for how much, the claim is covered.
 */
@Component
public class PolicyCoverageAgent {

    static final String POLICY_NUMBER_KEY = "policyNumber";
    private static final int TOP_K = 8;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public PolicyCoverageAgent(ChatClient.Builder builder, VectorStore vectorStore,
                               @Value("classpath:prompts/coverage-system.st") Resource systemPrompt) {
        this.chatClient = builder.defaultSystem(systemPrompt).build();
        this.vectorStore = vectorStore;
    }

    public CoverageAssessment assess(String policyNumber, ExtractedClaimData claim) {
        List<Document> clauses = vectorStore.similaritySearch(SearchRequest.builder()
                .query(claim.claimType() + " claim: " + claim.incidentDescription())
                .topK(TOP_K)
                .filterExpression(new FilterExpressionBuilder().eq(POLICY_NUMBER_KEY, policyNumber).build())
                .build());

        if (clauses.isEmpty()) {
            // No wording on file: never guess coverage, let a human decide.
            return new CoverageAssessment(false, null, List.of(), List.of(),
                    "No policy wording found for policy " + policyNumber + "; coverage could not be verified.");
        }

        String wording = clauses.stream().map(Document::getText).collect(Collectors.joining("\n---\n"));

        return chatClient.prompt()
                .user(user -> user.text("""
                                POLICY WORDING (retrieved excerpts):
                                {wording}

                                CLAIM:
                                {claim}
                                """)
                        .param("wording", wording)
                        .param("claim", claim.toString()))
                .call()
                .entity(CoverageAssessment.class);
    }
}
