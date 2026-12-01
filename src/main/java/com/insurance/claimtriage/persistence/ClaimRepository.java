package com.insurance.claimtriage.persistence;

import com.insurance.claimtriage.domain.Claim;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<Claim, UUID> {
}
