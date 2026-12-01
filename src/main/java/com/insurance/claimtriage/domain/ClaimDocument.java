package com.insurance.claimtriage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Metadata for an uploaded file; the bytes live in S3 under {@link #getStorageKey()}. */
@Entity
@Table(name = "claim_document")
public class ClaimDocument {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID claimId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType type;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private String storageKey;

    protected ClaimDocument() {
    }

    public ClaimDocument(UUID claimId, DocumentType type, String fileName, String contentType, String storageKey) {
        this.id = UUID.randomUUID();
        this.claimId = claimId;
        this.type = type;
        this.fileName = fileName;
        this.contentType = contentType;
        this.storageKey = storageKey;
    }

    public UUID getId() { return id; }
    public UUID getClaimId() { return claimId; }
    public DocumentType getType() { return type; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public String getStorageKey() { return storageKey; }
}
