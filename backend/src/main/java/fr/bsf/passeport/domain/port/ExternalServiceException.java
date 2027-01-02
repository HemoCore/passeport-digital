package fr.bsf.passeport.domain.port;

public abstract class ExternalServiceException extends RuntimeException {

    private final ExternalService service;

    protected ExternalServiceException(ExternalService service, String message, Throwable cause) {
        super(message, cause);
        this.service = service;
    }

    public ExternalService service() {
        return service;
    }
}
