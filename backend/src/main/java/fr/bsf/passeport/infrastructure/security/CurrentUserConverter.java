package fr.bsf.passeport.infrastructure.security;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.oauth2.jwt.Jwt;

import fr.bsf.passeport.domain.model.CurrentUser;
import fr.bsf.passeport.domain.model.Role;

public class CurrentUserConverter implements Converter<Jwt, CurrentUserAuthentication> {

    @Override
    public CurrentUserAuthentication convert(Jwt jwt) {
        CurrentUser user = new CurrentUser(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("email"),
                rolesOf(jwt));
        return new CurrentUserAuthentication(user, jwt);
    }

    private static Set<Role> rolesOf(Jwt jwt) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        if (jwt.getClaims().get("roles") instanceof Collection<?> codes) {
            codes.forEach(code -> Role.fromCode(String.valueOf(code)).ifPresent(roles::add));
        }
        return roles;
    }
}
