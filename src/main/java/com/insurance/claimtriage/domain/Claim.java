package com.insurance.claimtriage.domain;

import com.insurance.claimtriage.domain.model.Decision;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claim")
public class Claim {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String policyNumber;

    @Column(nullable = false)
    private String claimType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    private BigDecimal claimedAmount;
    private BigDecimal approvedAmount;
    private Integer fraudScore;

    @Enumerated(EnumType.STRING)
    private Decision decision;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Claim() {
    }

    public Claim(UUID id, String policyNumber, String claimType) {
        this.id = id;
        this.policyNumber = policyNumber;
        this.claimType = claimType;
        this.status = ClaimStatus.SUBMITTED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void moveTo(ClaimStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public void recordAssessment(BigDecimal claimedAmount, int fraudScore) {
        this.claimedAmount = claimedAmount;
        this.fraudScore = fraudScore;
        this.updatedAt = Instant.now();
    }

    public void recordDecision(Decision decision, BigDecimal approvedAmount, String summary, ClaimStatus status) {
        this.decision = decision;
        this.approvedAmount = approvedAmount;
        this.summary = summary;
        moveTo(status);
    }

    public UUID getId() { return id; }
    public String getPolicyNumber() { return policyNumber; }
    public String getClaimType() { return claimType; }
    public ClaimStatus getStatus() { return status; }
    public BigDecimal getClaimedAmount() { return claimedAmount; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public Integer getFraudScore() { return fraudScore; }
    public Decision getDecision() { return decision; }
    public String getSummary() { return summary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
