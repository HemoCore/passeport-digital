package fr.bsf.passeport.domain.port;

/** Thrown once the new attempt has failed too: the caller can then fall back on cached skills. */
public class SkillCatalogUnavailableException extends RuntimeException {

    public SkillCatalogUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}