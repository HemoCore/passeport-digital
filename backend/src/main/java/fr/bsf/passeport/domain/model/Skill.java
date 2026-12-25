package fr.bsf.passeport.domain.model;

import java.util.Objects;

/**
 * Skill of the Référentiel, identified by its stable code; never stored, its name is read again from the API.
 *
 * @param type plain text, not an enum: no screen uses it
 */
public record Skill(
        String code,
        String name,
        String type,
        String categoryCode,
        String categoryName,
        SkillStatus status) {

    public Skill {
        Objects.requireNonNull(code, "code is required");
        Objects.requireNonNull(name, "name is required");
        Objects.requireNonNull(status, "status is required");
    }
}
