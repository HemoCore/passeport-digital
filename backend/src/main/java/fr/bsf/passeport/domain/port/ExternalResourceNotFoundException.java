package fr.bsf.passeport.domain.port;

public class ExternalResourceNotFoundException extends ExternalServiceException {

    public ExternalResourceNotFoundException(ExternalService service, String message, Throwable cause) {
        super(service, message, cause);
    }
}
