package fr.bsf.passeport.domain.model;

/**
 * Kind of e-mail sent by the Passeport (also used for notification preferences).
 */
public enum EmailType {
    PROOF_VALIDATED, CHANGES_REQUESTED, PROOF_REJECTED, NEW_PROOF
}
