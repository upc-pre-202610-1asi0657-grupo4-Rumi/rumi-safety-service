package com.rumi.safety.application;

import java.util.List;
import java.util.Comparator;
import java.time.Instant;
import com.rumi.safety.domain.model.ChecklistResponse;
import com.rumi.safety.domain.repository.ChecklistResponseRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemoryChecklistResponseRepository implements ChecklistResponseRepository {

    private final Map<UUID, ChecklistResponse> responses = new HashMap<>();

    @Override
    public Optional<ChecklistResponse> findById(UUID id) {
        return Optional.ofNullable(responses.get(id));
    }

    @Override
    public ChecklistResponse save(ChecklistResponse response) {
        responses.put(response.id(), response);
        return response;
    }

    @Override
    public List<ChecklistResponse> findByBuilding(UUID buildingId, Instant from, Instant to, int limit) {
        return responses.values().stream()
                .filter(response -> response.buildingId().equals(buildingId)
                        && !response.submittedAt().isBefore(from) && response.submittedAt().isBefore(to))
                .sorted(Comparator.comparing(ChecklistResponse::submittedAt).reversed())
                .limit(limit)
                .toList();
    }

    int count() {
        return responses.size();
    }
}
