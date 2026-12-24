package fr.bsf.passeport.infrastructure.client.referentiel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
record SkillPageResponse(List<SkillResponse> content, PageMetadata page) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PageMetadata(int size, int number, long totalElements, int totalPages) {
    }
}