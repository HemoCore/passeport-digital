package fr.bsf.passeport.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record Deliverable(
        UUID id,
        UUID projectId,
        String title,
        String url,
        Instant validatedAt,
        int versionNumber,
        Set<UUID> contributorIds) {

    public Deliverable {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(projectId, "projectId is required");
        contributorIds = Set.copyOf(contributorIds);
    }

    public boolean canBeClaimedBy(UUID apprenticeId) {
        return contributorIds.contains(apprenticeId);
    }
}
