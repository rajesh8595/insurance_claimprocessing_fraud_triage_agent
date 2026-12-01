package com.insurance.claimtriage.persistence;

import com.insurance.claimtriage.domain.BillRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRecordRepository extends JpaRepository<BillRecord, UUID> {

    List<BillRecord> findByFingerprintAndClaimIdNot(String fingerprint, UUID claimId);

    boolean existsByClaimIdAndFingerprint(UUID claimId, String fingerprint);
}
