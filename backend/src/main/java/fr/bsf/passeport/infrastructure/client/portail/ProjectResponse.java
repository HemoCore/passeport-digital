package fr.bsf.passeport.infrastructure.client.portail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
record ProjectResponse(
        UUID id,
        String title,
        String problem,
        String objectives,
        String programCode,
        String status,
        LocalDate startDate,
        LocalDate endDate,
        Boolean confidential) {
}
