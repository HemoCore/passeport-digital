package fr.bsf.passeport.infrastructure.client.portail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
record ExpectedSkillResponse(String skillCode, String proofDetails) {
}
