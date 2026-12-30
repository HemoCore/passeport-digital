package fr.bsf.passeport.domain.model;

public enum SkillStatus {
    DRAFT, ACTIVE, DEPRECATED,
    // Status sent by the Référentiel but unknown here: the skill is kept, never dropped,
    // so that an acquired skill never disappears from a passport.
    UNKNOWN
}
