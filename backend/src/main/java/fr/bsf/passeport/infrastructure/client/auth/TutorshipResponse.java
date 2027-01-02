package fr.bsf.passeport.infrastructure.client.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
record TutorshipResponse(UserSummaryResponse apprentice) {
}
