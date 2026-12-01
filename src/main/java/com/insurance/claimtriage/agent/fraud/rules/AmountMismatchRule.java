package com.insurance.claimtriage.agent.fraud.rules;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.BillItem;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudSignal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Flags a claimed amount that exceeds what the attached bills add up to. */
@Component
public class AmountMismatchRule implements FraudRule {

    private final BigDecimal tolerance;

    public AmountMismatchRule(ClaimsProperties properties) {
        this.tolerance = properties.fraud().mismatchTolerance();
    }

    @Override
    public List<FraudSignal> evaluate(UUID claimId, ExtractedClaimData claim) {
        if (claim.claimedAmount() == null || claim.billsOrEmpty().isEmpty()) {
            return List.of();
        }
        BigDecimal billed = claim.billsOrEmpty().stream()
                .map(BillItem::totalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal allowed = billed.multiply(BigDecimal.ONE.add(tolerance));

        if (claim.claimedAmount().compareTo(allowed) > 0) {
            return List.of(new FraudSignal("CLAIMED_EXCEEDS_BILLS",
                    "Claimed amount " + claim.claimedAmount() + " exceeds the bill total " + billed, 35));
        }
        return List.of();
    }
}
