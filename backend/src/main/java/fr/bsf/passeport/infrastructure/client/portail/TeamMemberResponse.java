package fr.bsf.passeport.infrastructure.client.portail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
record TeamMemberResponse(UUID userId, String projectRole, Instant assignedAt, Instant removedAt) {
}
