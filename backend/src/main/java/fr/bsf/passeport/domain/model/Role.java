package fr.bsf.passeport.domain.model;

import java.util.Optional;

/** Role codes of bsf-auth. There is no "validator" role: the Passeport deduces it from these codes. */
public enum Role {
    ALTERNANT(Space.APPRENTICE),
    TUTEUR(Space.VALIDATOR),
    REFERENT_M2I(Space.VALIDATOR),
    REFERENT_MAALSI(Space.VALIDATOR),
    RESPONSABLE_PEDAGOGIQUE(Space.VALIDATOR),
    // No access to the Passeport
    ADMINISTRATEUR(null),
    PORTEUR(null),
    EXPERT(null);

    private final Space space;

    Role(Space space) {
        this.space = space;
    }

    public Optional<Space> space() {
        return Optional.ofNullable(space);
    }

    // Empty instead of an exception: a new role of bsf-auth must not break the login
    public static Optional<Role> fromCode(String code) {
        for (Role role : values()) {
            if (role.name().equals(code)) {
                return Optional.of(role);
            }
        }
        return Optional.empty();
    }
}
