package com.insurance.claimtriage.service;

import com.insurance.claimtriage.domain.Claim;
import com.insurance.claimtriage.domain.ClaimDocument;
import com.insurance.claimtriage.domain.ClaimStatus;
import com.insurance.claimtriage.domain.model.AdjudicationResult;
import com.insurance.claimtriage.messaging.ClaimEvent;
import com.insurance.claimtriage.messaging.ClaimEventPublisher;
import com.insurance.claimtriage.messaging.Topics;
import com.insurance.claimtriage.persistence.ClaimDocumentRepository;
import com.insurance.claimtriage.persistence.ClaimRepository;
import com.insurance.claimtriage.storage.DocumentStorage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Claim intake and claim state. */
@Service
public class ClaimService {

    private final ClaimRepository claims;
    private final ClaimDocumentRepository documents;
    private final DocumentStorage storage;
    private final ClaimEventPublisher events;
    private final TransactionTemplate transactions;

    public ClaimService(ClaimRepository claims, ClaimDocumentRepository documents, DocumentStorage storage,
                        ClaimEventPublisher events, TransactionTemplate transactions) {
        this.claims = claims;
        this.documents = documents;
        this.storage = storage;
        this.events = events;
        this.transactions = transactions;
    }

    /** Stores the files in S3, records the claim, then announces it on Kafka to start processing. */
    public Claim submit(String policyNumber, String claimType, List<UploadedDocument> uploads) {
        UUID claimId = UUID.randomUUID();
        List<ClaimDocument> stored = new ArrayList<>();
        for (UploadedDocument upload : uploads) {
            String key = "claims/" + claimId + "/" + UUID.randomUUID() + "-" + upload.fileName();
            storage.put(key, upload.content(), upload.contentType());
            stored.add(new ClaimDocument(claimId, upload.type(), upload.fileName(), upload.contentType(), key));
        }

        // Commit before publishing so the workflow never starts on a claim it cannot read yet.
        Claim claim = transactions.execute(status -> {
            Claim saved = claims.save(new Claim(claimId, policyNumber, claimType));
            documents.saveAll(stored);
            return saved;
        });
        events.publish(Topics.CLAIM_SUBMITTED, ClaimEvent.of(claimId, ClaimStatus.SUBMITTED.name(), null));
        return claim;
    }

    @Transactional(readOnly = true)
    public Claim get(UUID claimId) {
        return claims.findById(claimId).orElseThrow(() -> new ClaimNotFoundException(claimId));
    }

    @Transactional(readOnly = true)
    public List<ClaimDocument> documents(UUID claimId) {
        return documents.findByClaimId(claimId);
    }

    @Transactional
    public void moveTo(UUID claimId, ClaimStatus status) {
        get(claimId).moveTo(status);
    }

    @Transactional
    public void recordAssessment(UUID claimId, BigDecimal claimedAmount, int fraudScore) {
        get(claimId).recordAssessment(claimedAmount, fraudScore);
    }

    @Transactional
    public void recordDecision(UUID claimId, AdjudicationResult result, ClaimStatus status) {
        get(claimId).recordDecision(result.decision(), result.approvedAmount(), result.summary(), status);
    }
}
