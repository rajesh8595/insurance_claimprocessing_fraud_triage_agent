package com.insurance.claimtriage.persistence;

import com.insurance.claimtriage.domain.ProcedureTariff;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcedureTariffRepository extends JpaRepository<ProcedureTariff, String> {
}
