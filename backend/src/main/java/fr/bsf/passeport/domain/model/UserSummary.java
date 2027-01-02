package fr.bsf.passeport.domain.model;

import java.util.Objects;
import java.util.UUID;

public record UserSummary(UUID id, String lastName, String firstName, String email) {

    public UserSummary {
        Objects.requireNonNull(id, "id is required");
    }
}
