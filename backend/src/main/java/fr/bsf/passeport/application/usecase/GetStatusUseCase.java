package fr.bsf.passeport.application.usecase;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

/**
 * Tells that the API is running, with its version and active Spring profiles.
 */
@Service
public class GetStatusUseCase {

    public record Status(String version, List<String> profiles, Instant checkedAt) {
    }

    private final Environment environment;
    private final String version;

    public GetStatusUseCase(Environment environment, @Value("${passeport.version}") String version) {
        this.environment = environment;
        this.version = version;
    }

    public Status execute() {
        String[] active = environment.getActiveProfiles();
        List<String> profiles = List.of(active.length > 0 ? active : environment.getDefaultProfiles());
        return new Status(version, profiles, Instant.now());
    }
}