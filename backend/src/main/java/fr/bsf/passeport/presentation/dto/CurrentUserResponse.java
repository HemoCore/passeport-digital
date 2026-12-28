package fr.bsf.passeport.presentation.dto;

import java.util.List;
import java.util.UUID;

import fr.bsf.passeport.domain.model.CurrentUser;
import fr.bsf.passeport.domain.model.Role;
import fr.bsf.passeport.domain.model.Space;

/** {@code space} is null when the user has no access to the Passeport. */
public record CurrentUserResponse(UUID id, String email, List<Role> roles, Space space) {

    public static CurrentUserResponse from(CurrentUser user) {
        return new CurrentUserResponse(user.id(), user.email(), user.roles().stream().sorted().toList(),
                user.space().orElse(null));
    }
}
