package fr.bsf.passeport.domain.model;

/** What a screen shows for a skill; the "Compétence archivée" text itself is in the front. */
public record SkillLabel(String code, String name, boolean archived) {

    // Only DEPRECATED is archived: an UNKNOWN status is shown normally rather than wrongly greyed out
    public static SkillLabel of(Skill skill) {
        return new SkillLabel(skill.code(), skill.name(), skill.status() == SkillStatus.DEPRECATED);
    }

    // Unknown code or Référentiel unavailable: the code alone, so that the screen still shows something
    public static SkillLabel codeOnly(String code) {
        return new SkillLabel(code, code, false);
    }
}