package fr.bsf.passeport.application.exception;

/**
 * Stable error codes of the API (in English). The default message is shown to the user, in French.
 */
public enum ErrorCode {

    // General codes
    UNAUTHENTICATED("Vous devez vous connecter."),
    ACCESS_DENIED("Vous n'avez pas accès à cette ressource."),
    RESOURCE_NOT_FOUND("Ressource introuvable."),
    INVALID_REQUEST("La requête est invalide."),
    INTERNAL_ERROR("Une erreur inattendue s'est produite. Réessayez plus tard."),
    EXTERNAL_SERVICE_UNAVAILABLE("Un service partenaire ne répond pas pour le moment. Réessayez dans quelques instants."),

    // Business codes (HTTP 422)
    SKILL_ALREADY_ACQUIRED("Cette compétence est déjà acquise."),
    PROOF_ALREADY_DECIDED("Une décision a déjà été prise sur cette preuve."),
    COMMENT_REQUIRED("Un commentaire est obligatoire pour refuser ou demander un complément."),
    SELF_VALIDATION_FORBIDDEN("Vous ne pouvez pas valider vos propres preuves.");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}