package com.insurance.claimtriage.domain;

public enum ClaimStatus {
    SUBMITTED,
    EXTRACTING,
    ASSESSING,
    PENDING_ADJUSTER,
    APPROVED,
    REJECTED
}
