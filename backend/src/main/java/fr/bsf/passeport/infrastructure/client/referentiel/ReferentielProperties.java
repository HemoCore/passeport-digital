package fr.bsf.passeport.infrastructure.client.referentiel;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMax;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/**
 * @param timeout 60 s by default: the real API sleeps after 15 minutes without calls and takes up to 60 s to wake up
 */
@Validated
@ConfigurationProperties("passeport.referentiel")
public record ReferentielProperties(
        @NotNull URI baseUrl,
        @NotNull Duration timeout,
        @NotNull @DurationMin(minutes = 5) @DurationMax(minutes = 15) Duration cacheTtl) {
}