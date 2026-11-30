package com.rumi.safety.domain.repository;

import java.util.List;
import java.time.Instant;
import com.rumi.safety.domain.model.ChecklistResponse;

import java.util.Optional;
import java.util.UUID;

public interface ChecklistResponseRepository {

    Optional<ChecklistResponse> findById(UUID id);

    ChecklistResponse save(ChecklistResponse response);

    /** The responses of a building submitted in [from, to), newest first, at most {@code limit}. */
    List<ChecklistResponse> findByBuilding(UUID buildingId, Instant from, Instant to, int limit);
}
