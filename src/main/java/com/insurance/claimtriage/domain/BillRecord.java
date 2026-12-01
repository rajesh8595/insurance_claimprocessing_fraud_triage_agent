package com.insurance.claimtriage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Every bill seen on any claim, indexed by fingerprint so duplicates across claims can be found. */
@Entity
@Table(name = "bill_record")
public class BillRecord {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID claimId;

    private String providerName;
    private String billNumber;
    private LocalDate billDate;
    private BigDecimal amount;

    @Column(nullable = false)
    private String fingerprint;

    protected BillRecord() {
    }

    public BillRecord(UUID claimId, String providerName, String billNumber, LocalDate billDate,
                      BigDecimal amount, String fingerprint) {
        this.id = UUID.randomUUID();
        this.claimId = claimId;
        this.providerName = providerName;
        this.billNumber = billNumber;
        this.billDate = billDate;
        this.amount = amount;
        this.fingerprint = fingerprint;
    }

    public UUID getId() { return id; }
    public UUID getClaimId() { return claimId; }
    public String getProviderName() { return providerName; }
    public String getBillNumber() { return billNumber; }
    public LocalDate getBillDate() { return billDate; }
    public BigDecimal getAmount() { return amount; }
    public String getFingerprint() { return fingerprint; }
}
