package fr.bsf.passeport.infrastructure.security;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties("passeport.auth")
public record AuthProperties(@NotBlank String issuer, @NotBlank String clientId, @NotNull URI jwksUri,
                             @DefaultValue TestTokens testTokens) {

    public record TestTokens(@DefaultValue("false") boolean enabled, @DefaultValue("30m") Duration lifetime) {
    }
}
