package com.insurance.claimtriage.agent.fraud.rules;

import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudSignal;
import java.util.List;
import java.util.UUID;

/** A deterministic fraud check. Add a new check by adding a new {@code @Component} implementation. */
public interface FraudRule {

    List<FraudSignal> evaluate(UUID claimId, ExtractedClaimData claim);
}
