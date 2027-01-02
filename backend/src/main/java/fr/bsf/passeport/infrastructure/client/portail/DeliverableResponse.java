package fr.bsf.passeport.infrastructure.client.portail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
record DeliverableResponse(
        UUID id,
        UUID projectId,
        String title,
        String url,
        String status,
        Instant validatedAt,
        int versionNumber,
        List<Contributor> contributors) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Contributor(UUID userId) {
    }
}
