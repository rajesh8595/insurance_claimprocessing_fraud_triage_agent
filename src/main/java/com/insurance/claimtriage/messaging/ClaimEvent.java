package com.insurance.claimtriage.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * @param detail decision name or adjuster-facing summary, depending on the topic
 */
public record ClaimEvent(UUID claimId, String status, String detail, Instant occurredAt) {

    public static ClaimEvent of(UUID claimId, String status, String detail) {
        return new ClaimEvent(claimId, status, detail, Instant.now());
    }
}
