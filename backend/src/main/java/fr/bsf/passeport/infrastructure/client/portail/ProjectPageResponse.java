package fr.bsf.passeport.infrastructure.client.portail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
record ProjectPageResponse(List<ProjectResponse> content, int page, int size, long totalElements, int totalPages) {
}
