package fr.bsf.passeport.domain.model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record Project(
        UUID id,
        String title,
        String problem,
        String objectives,
        String programCode,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate,
        boolean confidential) {

    public Project {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(title, "title is required");
        Objects.requireNonNull(status, "status is required");
    }
}
