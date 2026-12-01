package com.insurance.claimtriage.agent.fraud.rules;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.BillItem;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudSignal;
import com.insurance.claimtriage.domain.model.LineItem;
import com.insurance.claimtriage.persistence.ProcedureTariffRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Flags bill line items priced above the reference tariff (plus a tolerance). */
@Component
public class InflatedAmountRule implements FraudRule {

    private final ProcedureTariffRepository tariffs;
    private final BigDecimal tolerance;

    public InflatedAmountRule(ProcedureTariffRepository tariffs, ClaimsProperties properties) {
        this.tariffs = tariffs;
        this.tolerance = properties.fraud().tariffTolerance();
    }

    @Override
    public List<FraudSignal> evaluate(UUID claimId, ExtractedClaimData claim) {
        List<FraudSignal> signals = new ArrayList<>();
        for (BillItem bill : claim.billsOrEmpty()) {
            for (LineItem item : bill.lineItemsOrEmpty()) {
                if (item.code() == null || item.amount() == null) {
                    continue;
                }
                tariffs.findById(item.code()).ifPresent(tariff -> {
                    BigDecimal limit = tariff.getMaxAmount().multiply(tolerance);
                    if (item.amount().compareTo(limit) > 0) {
                        signals.add(new FraudSignal("INFLATED_AMOUNT",
                                item.description() + " (" + item.code() + ") billed at " + item.amount()
                                        + ", reference maximum is " + tariff.getMaxAmount(), 30));
                    }
                });
            }
        }
        return signals;
    }
}
