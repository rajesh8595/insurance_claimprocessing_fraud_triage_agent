package com.insurance.claimtriage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Reference price for a billable item, used to spot inflated amounts. */
@Entity
@Table(name = "procedure_tariff")
public class ProcedureTariff {

    @Id
    private String code;

    private String description;

    @Column(nullable = false)
    private BigDecimal maxAmount;

    protected ProcedureTariff() {
    }

    public String getCode() { return code; }
    public String getDescription() { return description; }
    public BigDecimal getMaxAmount() { return maxAmount; }
}
