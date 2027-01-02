package fr.bsf.passeport.domain.model;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record ProgramContact(UUID id, String lastName, String firstName, String email, Set<Role> roles) {

    public ProgramContact {
        Objects.requireNonNull(id, "id is required");
        roles = Set.copyOf(roles);
    }
}
