package fr.bsf.passeport.application.exception;

/**
 * Base class of the exceptions thrown by the use cases.
 * The presentation layer turns them into the common error format.
 */
public abstract class ApplicationException extends RuntimeException {

    private final ErrorCode code;

    protected ApplicationException(ErrorCode code, String message) {
        super(message != null ? message : code.defaultMessage());
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}