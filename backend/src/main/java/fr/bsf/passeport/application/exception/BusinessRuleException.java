package fr.bsf.passeport.application.exception;

/**
 * A business rule forbids the action (HTTP 422), for example {@link ErrorCode#SKILL_ALREADY_ACQUIRED}.
 */
public class BusinessRuleException extends ApplicationException {

    public BusinessRuleException(ErrorCode code) {
        super(code, null);
    }

    public BusinessRuleException(ErrorCode code, String message) {
        super(code, message);
    }
}