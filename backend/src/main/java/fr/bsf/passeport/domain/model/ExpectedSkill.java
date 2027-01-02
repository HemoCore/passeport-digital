package fr.bsf.passeport.domain.model;

import java.util.Objects;

public record ExpectedSkill(String skillCode, String proofDetails) {

    public ExpectedSkill {
        Objects.requireNonNull(skillCode, "skillCode is required");
    }
}
