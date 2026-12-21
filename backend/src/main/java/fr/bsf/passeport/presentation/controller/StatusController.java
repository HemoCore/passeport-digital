package fr.bsf.passeport.presentation.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.bsf.passeport.application.usecase.GetStatusUseCase;
import fr.bsf.passeport.presentation.dto.StatusResponse;

/**
 * Technical check: the API is running.
 */
@RestController
@RequestMapping("/api/v1/status")
public class StatusController {

    private final GetStatusUseCase getStatus;

    public StatusController(GetStatusUseCase getStatus) {
        this.getStatus = getStatus;
    }

    @GetMapping
    public StatusResponse status() {
        return StatusResponse.from(getStatus.execute());
    }
}