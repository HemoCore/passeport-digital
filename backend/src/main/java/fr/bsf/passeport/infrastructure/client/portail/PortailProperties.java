package fr.bsf.passeport.infrastructure.client.portail;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties("passeport.portail")
public record PortailProperties(@NotNull URI baseUrl, @NotNull Duration timeout) {
}
