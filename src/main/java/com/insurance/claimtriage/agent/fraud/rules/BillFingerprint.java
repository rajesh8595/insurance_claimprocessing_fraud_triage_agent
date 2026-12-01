package com.insurance.claimtriage.agent.fraud.rules;

import com.insurance.claimtriage.domain.model.BillItem;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/** Identity of a bill that survives OCR noise in spacing, punctuation and letter case. */
public final class BillFingerprint {

    private BillFingerprint() {
    }

    public static String of(BillItem bill) {
        String amount = bill.totalAmount() == null ? "" : bill.totalAmount().stripTrailingZeros().toPlainString();
        String raw = normalize(bill.providerName()) + "|" + normalize(bill.billNumber()) + "|" + amount;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
