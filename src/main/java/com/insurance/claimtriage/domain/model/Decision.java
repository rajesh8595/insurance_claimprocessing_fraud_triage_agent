package com.insurance.claimtriage.domain.model;

/** The system never rejects a claim on its own: anything not auto-approved goes to a human. */
public enum Decision {
    AUTO_APPROVED,
    ROUTED_TO_ADJUSTER,
    APPROVED_BY_ADJUSTER,
    REJECTED_BY_ADJUSTER
}
