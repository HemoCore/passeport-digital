package fr.bsf.passeport.presentation.error;

import java.time.Instant;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import fr.bsf.passeport.application.exception.ApplicationException;
import fr.bsf.passeport.application.exception.ErrorCode;
import fr.bsf.passeport.domain.port.ExternalAccessDeniedException;
import fr.bsf.passeport.domain.port.ExternalAuthenticationException;
import fr.bsf.passeport.domain.port.ExternalResourceNotFoundException;
import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ExternalServiceException;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Turns every exception raised by a controller into the common error format.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Exceptions thrown by the use cases. */
    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ApiError> handleApplication(ApplicationException ex, HttpServletRequest request) {
        return build(statusOf(ex.getCode()), ex.getCode(), ex.getMessage(), request);
    }

    /** Invalid request body (Bean Validation on a {@code @Valid} DTO). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " : " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        if (message.isEmpty()) {
            message = ErrorCode.INVALID_REQUEST.defaultMessage();
        }
        return build(HttpStatusCode.valueOf(400), ErrorCode.INVALID_REQUEST, message, request);
    }

    /** Unreadable JSON body or parameter of the wrong type (for example a bad UUID). */
    @ExceptionHandler({HttpMessageNotReadableException.class, TypeMismatchException.class})
    public ResponseEntity<ApiError> handleBadInput(Exception ex, HttpServletRequest request) {
        return build(HttpStatusCode.valueOf(400), ErrorCode.INVALID_REQUEST,
                ErrorCode.INVALID_REQUEST.defaultMessage(), request);
    }

    /** No token, or a token refused by the security layer (expired, wrong signature or issuer). */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        return build(HttpStatusCode.valueOf(401), ErrorCode.UNAUTHENTICATED,
                ErrorCode.UNAUTHENTICATED.defaultMessage(), request);
    }

    /** Valid token, but the user's roles do not allow the action (URL rules and {@code @PreAuthorize}). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatusCode.valueOf(403), ErrorCode.ACCESS_DENIED,
                ErrorCode.ACCESS_DENIED.defaultMessage(), request);
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ApiError> handleExternalService(ExternalServiceException ex, HttpServletRequest request) {
        ErrorCode code;
        if (ex instanceof ExternalAuthenticationException) {
            code = ErrorCode.UNAUTHENTICATED;
        } else if (ex instanceof ExternalAccessDeniedException) {
            code = ErrorCode.ACCESS_DENIED;
        } else if (ex instanceof ExternalResourceNotFoundException) {
            code = ErrorCode.RESOURCE_NOT_FOUND;
        } else {
            log.warn("{} unavailable on {} {}: {}", ex.service(), request.getMethod(), request.getRequestURI(),
                    ex.getMessage());
            return build(statusOf(ErrorCode.EXTERNAL_SERVICE_UNAVAILABLE), ErrorCode.EXTERNAL_SERVICE_UNAVAILABLE,
                    unavailableMessage(ex.service()), request);
        }
        return build(statusOf(code), code, code.defaultMessage(), request);
    }

    static String unavailableMessage(ExternalService service) {
        return switch (service) {
            case PORTAIL -> "Le Portail ne répond pas pour le moment. Réessayez dans quelques instants.";
            case BSF_AUTH -> "Le service de connexion ne répond pas pour le moment. Réessayez dans quelques instants.";
        };
    }

    /** Spring MVC errors (unknown route, wrong method...) and unexpected errors. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            ErrorCode code = codeFor(status);
            return build(status, code, code.defaultMessage(), request);
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatusCode.valueOf(500), ErrorCode.INTERNAL_ERROR,
                ErrorCode.INTERNAL_ERROR.defaultMessage(), request);
    }

    /** HTTP status of each error code. */
    static HttpStatusCode statusOf(ErrorCode code) {
        int status = switch (code) {
            case INVALID_REQUEST -> 400;
            case UNAUTHENTICATED -> 401;
            case ACCESS_DENIED -> 403;
            case RESOURCE_NOT_FOUND -> 404;
            case INTERNAL_ERROR -> 500;
            case EXTERNAL_SERVICE_UNAVAILABLE -> 503;
            case SKILL_ALREADY_ACQUIRED, PROOF_ALREADY_DECIDED,
                 COMMENT_REQUIRED, SELF_VALIDATION_FORBIDDEN -> 422;
        };
        return HttpStatusCode.valueOf(status);
    }

    /** General error code for an HTTP status raised by Spring. */
    static ErrorCode codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 401 -> ErrorCode.UNAUTHENTICATED;
            case 403 -> ErrorCode.ACCESS_DENIED;
            case 404 -> ErrorCode.RESOURCE_NOT_FOUND;
            default -> status.is4xxClientError() ? ErrorCode.INVALID_REQUEST : ErrorCode.INTERNAL_ERROR;
        };
    }

    private static ResponseEntity<ApiError> build(HttpStatusCode status, ErrorCode code, String message,
                                                  HttpServletRequest request) {
        ApiError body = new ApiError(Instant.now(), status.value(), code.name(), message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}