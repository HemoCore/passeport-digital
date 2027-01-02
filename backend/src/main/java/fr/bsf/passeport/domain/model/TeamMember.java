package fr.bsf.passeport.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TeamMember(UUID userId, String projectRole, Instant assignedAt, Instant removedAt) {

    public TeamMember {
        Objects.requireNonNull(userId, "userId is required");
        Objects.requireNonNull(assignedAt, "assignedAt is required");
    }

    public boolean isActive() {
        return removedAt == null;
    }
}
