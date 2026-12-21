package fr.bsf.passeport.domain.model;

/**
 * Sending state of an e-mail in the outbox.
 */
public enum EmailStatus {
    PENDING, SENT, FAILED
}
