package fr.bsf.passeport.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
record ApiErrorResponse(String timestamp, Integer status, String code, String message, String path) {
}
