package fr.bsf.passeport.domain.port;

public class ExternalAuthenticationException extends ExternalServiceException {

    public ExternalAuthenticationException(ExternalService service, String message, Throwable cause) {
        super(service, message, cause);
    }
}
