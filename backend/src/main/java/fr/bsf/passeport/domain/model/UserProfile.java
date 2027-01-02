package fr.bsf.passeport.domain.model;

import java.util.Objects;
import java.util.UUID;

public record UserProfile(
        UUID id,
        String lastName,
        String firstName,
        String email,
        boolean active,
        String programCode,
        String cohort) {

    public UserProfile {
        Objects.requireNonNull(id, "id is required");
    }
}
