package com.insurance.claimtriage.api.dto;

import java.math.BigDecimal;

public record AdjusterReviewRequest(boolean approved, BigDecimal approvedAmount, String adjusterId, String notes) {
}
