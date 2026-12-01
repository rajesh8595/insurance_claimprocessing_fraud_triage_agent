package com.insurance.claimtriage.agent.fraud.rules;

import com.insurance.claimtriage.domain.BillRecord;
import com.insurance.claimtriage.domain.model.BillItem;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.domain.model.FraudSignal;
import com.insurance.claimtriage.persistence.BillRecordRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Flags a bill submitted twice on this claim, or already submitted on another claim. */
@Component
public class DuplicateBillRule implements FraudRule {

    private final BillRecordRepository bills;

    public DuplicateBillRule(BillRecordRepository bills) {
        this.bills = bills;
    }

    @Override
    @Transactional
    public List<FraudSignal> evaluate(UUID claimId, ExtractedClaimData claim) {
        List<FraudSignal> signals = new ArrayList<>();
        Set<String> seenOnThisClaim = new HashSet<>();

        for (BillItem bill : claim.billsOrEmpty()) {
            String fingerprint = BillFingerprint.of(bill);

            if (!seenOnThisClaim.add(fingerprint)) {
                signals.add(new FraudSignal("DUPLICATE_BILL_SAME_CLAIM",
                        "Bill " + bill.billNumber() + " from " + bill.providerName()
                                + " appears more than once on this claim", 40));
                continue;
            }

            List<BillRecord> earlier = bills.findByFingerprintAndClaimIdNot(fingerprint, claimId);
            if (!earlier.isEmpty()) {
                signals.add(new FraudSignal("DUPLICATE_BILL_OTHER_CLAIM",
                        "Bill " + bill.billNumber() + " from " + bill.providerName()
                                + " was already submitted on claim " + earlier.getFirst().getClaimId(), 60));
            }

            // Remember this bill for future claims. The exists-check keeps activity retries idempotent.
            if (!bills.existsByClaimIdAndFingerprint(claimId, fingerprint)) {
                bills.save(new BillRecord(claimId, bill.providerName(), bill.billNumber(), bill.billDate(),
                        bill.totalAmount(), fingerprint));
            }
        }
        return signals;
    }
}
