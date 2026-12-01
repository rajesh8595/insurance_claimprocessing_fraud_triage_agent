package com.insurance.claimtriage.domain.model;

import java.util.List;

/** Output of the fraud scoring agent. Score is 0 (clean) to 100 (near-certain fraud). */
public record FraudAssessment(int score, List<FraudSignal> signals, String reasoning) {
}
