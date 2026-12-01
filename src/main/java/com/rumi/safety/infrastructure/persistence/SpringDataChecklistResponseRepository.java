package com.rumi.safety.infrastructure.persistence;

import java.util.List;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataChecklistResponseRepository extends JpaRepository<ChecklistResponseJpaEntity, UUID> {

    List<ChecklistResponseJpaEntity> findByBuildingIdAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThanOrderBySubmittedAtDescIdDesc(
            UUID buildingId, Instant from, Instant to, Pageable page);
}
