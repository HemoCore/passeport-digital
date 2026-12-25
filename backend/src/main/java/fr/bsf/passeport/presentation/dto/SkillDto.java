package fr.bsf.passeport.presentation.dto;

import fr.bsf.passeport.domain.model.SkillLabel;

/** Skill as sent to the front, inside the answers of the screens (passport, proofs…). */
public record SkillDto(String code, String name, boolean archived) {

    public static SkillDto from(SkillLabel label) {
        return new SkillDto(label.code(), label.name(), label.archived());
    }
}