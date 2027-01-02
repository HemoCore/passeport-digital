package fr.bsf.passeport.infrastructure.client.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
record UserProfilePageResponse(List<UserProfileResponse> content, int page, int size, long totalElements,
                               int totalPages) {
}
