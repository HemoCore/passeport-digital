package fr.bsf.passeport.domain.model;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The signed-in user, read from the access token; {@code id} is the {@code sub} claim. */
public record CurrentUser(UUID id, String email, Set<Role> roles) {

    public CurrentUser {
        roles = Set.copyOf(roles);
    }

    /** The only space this user can open, empty when no role gives access to the Passeport. */
    public Optional<Space> space() {
        // ALTERNANT is exclusive in bsf-auth; checked first so that an apprentice never reaches the validation
        if (roles.contains(Role.ALTERNANT)) {
            return Optional.of(Space.APPRENTICE);
        }
        return roles.stream().flatMap(role -> role.space().stream()).findFirst();
    }
}
