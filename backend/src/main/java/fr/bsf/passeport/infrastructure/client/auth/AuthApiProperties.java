package fr.bsf.passeport.infrastructure.client.auth;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties("passeport.auth-api")
public record AuthApiProperties(@NotNull URI baseUrl, @NotNull Duration timeout) {
}
