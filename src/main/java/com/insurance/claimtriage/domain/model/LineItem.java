package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;

public record LineItem(String code, String description, BigDecimal amount) {
}
