package fr.bsf.passeport.domain.model;

/**
 * Status of one skill in a proof, decided skill by skill by a validator.
 */
public enum ProofSkillStatus {
    PENDING, CHANGES_REQUESTED, VALIDATED, REJECTED
}
