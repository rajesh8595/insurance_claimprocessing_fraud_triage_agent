package com.insurance.claimtriage.agent.adjudication;

import static org.assertj.core.api.Assertions.assertThat;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.CoverageAssessment;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudAssessment;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AdjudicationPolicyTest {

    private final AdjudicationPolicy policy = new AdjudicationPolicy(new ClaimsProperties(
            new ClaimsProperties.Adjudication(new BigDecimal("50000"), 30), null, null, null));

    @Test
    void cleanCoveredClaimUnderTheLimitIsAutoApproved() {
        ExtractedClaimData claim = claim("12000", List.of());
        CoverageAssessment coverage = coverage(true, "10000", List.of());

        assertThat(policy.routingReasons(claim, coverage, fraud(5))).isEmpty();
        assertThat(policy.payableAmount(claim, coverage)).isEqualByComparingTo("10000");
    }

    @Test
    void fraudScoreAtThresholdRoutesToAdjuster() {
        assertThat(policy.routingReasons(claim("12000", List.of()), coverage(true, "12000", List.of()), fraud(30)))
                .singleElement().asString().contains("Fraud score 30");
    }

    @Test
    void amountAboveLimitRoutesToAdjuster() {
        assertThat(policy.routingReasons(claim("50001", List.of()), coverage(true, "50001", List.of()), fraud(0)))
                .singleElement().asString().contains("auto-approve limit");
    }

    @Test
    void uncoveredClaimIsRoutedNotRejected() {
        assertThat(policy.routingReasons(claim("100", List.of()), coverage(false, null, List.of()), fraud(0)))
                .containsExactly("Not covered by the policy wording");
    }

    @Test
    void exclusionsExtractionWarningsAndUnreadableAmountEachRoute() {
        List<String> reasons = policy.routingReasons(claim(null, List.of("page 2 illegible")),
                coverage(true, "500", List.of("pre-existing condition")), fraud(0));

        assertThat(reasons).hasSize(3);
    }

    private static ExtractedClaimData claim(String amount, List<String> warnings) {
        return new ExtractedClaimData("A. Claimant", "POL-1", "HEALTH", null, "Hospital stay",
                amount == null ? null : new BigDecimal(amount), "INR", List.of(), List.of(), warnings);
    }

    private static CoverageAssessment coverage(boolean covered, String amount, List<String> exclusions) {
        return new CoverageAssessment(covered, amount == null ? null : new BigDecimal(amount), List.of(),
                exclusions, "");
    }

    private static FraudAssessment fraud(int score) {
        return new FraudAssessment(score, List.of(), "");
    }
}
