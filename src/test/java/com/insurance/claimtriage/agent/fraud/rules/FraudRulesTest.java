package com.insurance.claimtriage.agent.fraud.rules;

import static org.assertj.core.api.Assertions.assertThat;

import com.insurance.claimtriage.config.ClaimsProperties;
import com.insurance.claimtriage.domain.model.BillItem;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FraudRulesTest {

    private final AmountMismatchRule mismatchRule = new AmountMismatchRule(new ClaimsProperties(
            null, new ClaimsProperties.Fraud(new BigDecimal("1.25"), new BigDecimal("0.05")), null, null));

    @Test
    void claimedAmountWithinToleranceOfBillsIsNotFlagged() {
        assertThat(mismatchRule.evaluate(UUID.randomUUID(), claim("1040", bill("B-1", "1000")))).isEmpty();
    }

    @Test
    void claimedAmountAboveBillTotalIsFlagged() {
        assertThat(mismatchRule.evaluate(UUID.randomUUID(), claim("1500", bill("B-1", "600"), bill("B-2", "400"))))
                .singleElement()
                .satisfies(signal -> assertThat(signal.code()).isEqualTo("CLAIMED_EXCEEDS_BILLS"));
    }

    @Test
    void fingerprintIgnoresCasePunctuationAndTrailingZeros() {
        BillItem printed = new BillItem("City Hospital, Ltd.", "INV-0042", null, new BigDecimal("1000.00"), null);
        BillItem rescanned = new BillItem("CITY HOSPITAL LTD", "inv 0042", null, new BigDecimal("1000"), null);

        assertThat(BillFingerprint.of(printed)).isEqualTo(BillFingerprint.of(rescanned));
    }

    @Test
    void fingerprintDiffersWhenAmountDiffers() {
        assertThat(BillFingerprint.of(bill("INV-1", "1000"))).isNotEqualTo(BillFingerprint.of(bill("INV-1", "1001")));
    }

    private static BillItem bill(String number, String amount) {
        return new BillItem("City Hospital", number, null, new BigDecimal(amount), List.of());
    }

    private static ExtractedClaimData claim(String claimed, BillItem... bills) {
        return new ExtractedClaimData("A. Claimant", "POL-1", "HEALTH", null, "Hospital stay",
                new BigDecimal(claimed), "INR", List.of(bills), List.of(), List.of());
    }
}
