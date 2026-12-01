package com.insurance.claimtriage.domain.model;

/** One reason for suspicion. Weight is its contribution to the 0-100 fraud score. */
public record FraudSignal(String code, String description, int weight) {
}
