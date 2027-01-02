package fr.bsf.passeport.domain.port;

public class ExternalAccessDeniedException extends ExternalServiceException {

    public ExternalAccessDeniedException(ExternalService service, String message, Throwable cause) {
        super(service, message, cause);
    }
}
