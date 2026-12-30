package fr.bsf.passeport.infrastructure.client.referentiel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Status and type read as text, so that a value unknown to the Passeport never breaks the reading. */
@JsonIgnoreProperties(ignoreUnknown = true)
record SkillResponse(
        String code,
        String name,
        String type,
        String status,
        CategorySummary category) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CategorySummary(String code, String name) {
    }
}