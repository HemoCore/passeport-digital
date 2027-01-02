package fr.bsf.passeport.domain.port;

public class ExternalServiceUnavailableException extends ExternalServiceException {

    public ExternalServiceUnavailableException(ExternalService service, String message, Throwable cause) {
        super(service, message, cause);
    }
}
