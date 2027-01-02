package fr.bsf.passeport.infrastructure.client;

import fr.bsf.passeport.domain.port.ExternalAccessDeniedException;
import fr.bsf.passeport.domain.port.ExternalAuthenticationException;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.function.Supplier;

public final class ExternalApiCall {

    private static final Logger log = LoggerFactory.getLogger(ExternalApiCall.class);

    private ExternalApiCall() {
    }

    public static <T> T call(ExternalService service, String description, Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.Unauthorized e) {
            log.info("{} refused the token ({}), code {}", service, description, errorCode(e));
            throw new ExternalAuthenticationException(service, service + " refused the token: " + description, e);
        } catch (HttpClientErrorException.Forbidden e) {
            log.info("{} denied access ({}), code {}", service, description, errorCode(e));
            throw new ExternalAccessDeniedException(service, service + " denied access: " + description, e);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ExternalResourceNotFoundException(service, "Not found in " + service + ": " + description, e);
        } catch (HttpServerErrorException e) {
            log.error("{} answered {} ({}), code {}", service, e.getStatusCode().value(), description, errorCode(e));
            throw new ExternalServiceUnavailableException(service, service + " unavailable: " + description, e);
        } catch (ResourceAccessException e) {
            log.error("{} did not answer ({}): {}", service, description, e.getMessage());
            throw new ExternalServiceUnavailableException(service, service + " unavailable: " + description, e);
        } catch (RestClientResponseException e) {
            log.error("Unexpected {} from {} ({}), code {}", e.getStatusCode().value(), service, description, errorCode(e));
            throw new ExternalServiceUnavailableException(service, "Unexpected answer from " + service + ": " + description, e);
        } catch (RestClientException e) {
            log.error("Unreadable answer from {} ({}): {}", service, description, e.getMessage());
            throw new ExternalServiceUnavailableException(service, "Unreadable answer from " + service + ": " + description, e);
        }
    }

    private static String errorCode(RestClientResponseException e) {
        try {
            ApiErrorResponse error = e.getResponseBodyAs(ApiErrorResponse.class);
            return error != null && error.code() != null ? error.code() : "none";
        } catch (RuntimeException unreadable) {
            return "none";
        }
    }
}
