package fr.bsf.passeport.infrastructure.client.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
record UserSummaryResponse(UUID id, String lastName, String firstName, String email) {
}
