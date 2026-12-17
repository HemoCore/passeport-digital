package fr.bsf.passeport.presentation.dto;

import java.time.Instant;
import java.util.List;

import fr.bsf.passeport.application.usecase.GetStatusUseCase;

/**
 * Response of {@code GET /api/v1/status}.
 */
public record StatusResponse(String status, String application, String version,
                             List<String> profiles, Instant timestamp) {

    public static StatusResponse from(GetStatusUseCase.Status status) {
        return new StatusResponse("UP", "passeport", status.version(), status.profiles(), status.checkedAt());
    }
}