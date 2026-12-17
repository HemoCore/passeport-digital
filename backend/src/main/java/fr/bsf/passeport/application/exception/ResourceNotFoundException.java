package fr.bsf.passeport.application.exception;

/**
 * The requested resource does not exist (HTTP 404).
 */
public class ResourceNotFoundException extends ApplicationException {

    public ResourceNotFoundException(String message) {
        super(ErrorCode.RESOURCE_NOT_FOUND, message);
    }
}