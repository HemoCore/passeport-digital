package fr.bsf.passeport.infrastructure.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import fr.bsf.passeport.domain.model.CurrentUser;

/** Gives {@code @AuthenticationPrincipal CurrentUser} to controllers; the token stays in the credentials. */
public class CurrentUserAuthentication extends AbstractAuthenticationToken {

    public static final String APPRENTICE_SPACE = "SPACE_APPRENTICE";
    public static final String VALIDATOR_SPACE = "SPACE_VALIDATOR";

    private final CurrentUser user;
    private final Jwt token;

    public CurrentUserAuthentication(CurrentUser user, Jwt token) {
        super(authoritiesOf(user));
        this.user = user;
        this.token = token;
        setAuthenticated(true);
    }

    private static List<GrantedAuthority> authoritiesOf(CurrentUser user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        user.roles().forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name())));
        user.space().ifPresent(space -> authorities.add(new SimpleGrantedAuthority("SPACE_" + space.name())));
        return authorities;
    }

    @Override
    public CurrentUser getPrincipal() {
        return user;
    }

    @Override
    public Jwt getCredentials() {
        return token;
    }

    @Override
    public String getName() {
        return user.id().toString();
    }
}
